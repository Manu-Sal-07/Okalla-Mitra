// Razorpay in TEST mode only. In live mode a plain checkout would pay Okalla Mitra, not the
// worker; that needs Razorpay Route and KYC first (docs/CTO_REVIEW.md, P4).

const API = 'https://api.razorpay.com/v1';
export const METHOD = 'RAZORPAY_TEST';

/** A problem worth telling the app about; index.js turns `code` into an HttpsError. */
export class AppError extends Error {
  constructor(code, message) {
    super(message);
    this.code = code;
  }
}

export function razorpay(keyId, keySecret, fetchFn = fetch) {
  if (!keyId.startsWith('rzp_test_')) throw new AppError('failed-precondition', 'Only Razorpay test keys are allowed');
  const auth = 'Basic ' + Buffer.from(`${keyId}:${keySecret}`).toString('base64');
  const call = async (path, body) => {
    const res = await fetchFn(API + path, {
      method: body ? 'POST' : 'GET',
      headers: { Authorization: auth, 'Content-Type': 'application/json' },
      body: body && JSON.stringify(body),
      signal: AbortSignal.timeout(15000)
    });
    if (!res.ok) throw new AppError('unavailable', `Razorpay answered ${res.status}`);
    return res.json();
  };
  return {
    createOrder: (paise, contractId) =>
      call('/orders', { amount: paise, currency: 'INR', receipt: contractId.slice(0, 40), payment_capture: 1, notes: { contractId } }),
    /** The payment that settled the order, or null while it is unpaid. */
    async paidWith(orderId) {
      const { items } = await call(`/orders/${orderId}/payments`);
      return items.find((p) => p.status === 'captured') ?? null;
    }
  };
}

export function paiseDue(contract) {
  const rupees = contract.totalAmount > 0 ? contract.totalAmount : contract.agreedWage * Math.max(contract.durationDays ?? 1, 1);
  return Math.round(rupees * 100);
}

async function payableContract(db, contractId, uid) {
  if (typeof contractId !== 'string' || !/^[\w-]{1,200}$/.test(contractId)) throw new AppError('invalid-argument', 'Bad contract id');
  const contract = (await db.doc(`contracts/${contractId}`).get()).data();
  if (!contract || contract.farmerId !== uid) throw new AppError('permission-denied', 'Not your contract');
  return contract;
}

/** Starts a checkout. If an earlier checkout was already paid (the app was closed), records it instead. */
export async function startPayment(db, rzp, keyId, uid, contractId) {
  const contract = await payableContract(db, contractId, uid);
  if (contract.contractStatus !== 'PAYMENT_PENDING') throw new AppError('failed-precondition', 'Nothing to pay');
  if (await finishPayment(db, rzp, uid, contractId)) return { paid: true };

  const amount = paiseDue(contract);
  const orderRef = db.doc(`paymentOrders/${contractId}`);
  const open = (await orderRef.get()).data();
  if (open && !open.recorded && open.amount === amount && open.keyId === keyId) return { paid: false, orderId: open.orderId, amount, keyId };
  // shortcut: two phones paying one contract at the same moment could each open an order; fine for test
  // money, needs a transaction before live payments.
  const order = await rzp.createOrder(amount, contractId);
  await orderRef.set({ orderId: order.id, amount, keyId, farmerId: uid, recorded: false, createdAt: new Date() });
  return { paid: false, orderId: order.id, amount, keyId };
}

/** Asks Razorpay, never the app, whether the order was paid. Returns true once the contract says PAID. */
export async function finishPayment(db, rzp, uid, contractId) {
  await payableContract(db, contractId, uid);
  const orderRef = db.doc(`paymentOrders/${contractId}`);
  const open = (await orderRef.get()).data();
  if (!open || open.recorded) return false;
  const payment = await rzp.paidWith(open.orderId);
  if (!payment || payment.amount !== open.amount) return false;

  return db.runTransaction(async (tx) => {
    const contractRef = db.doc(`contracts/${contractId}`);
    const contract = (await tx.get(contractRef)).data();
    const order = (await tx.get(orderRef)).data();
    if (order.orderId !== open.orderId) return false;
    if (order.recorded) return contract.contractStatus === 'PAID';
    if (contract.contractStatus !== 'PAYMENT_PENDING') return false;
    const now = new Date();
    const paid = { paymentStatus: 'MARKED_PAID', paymentMethod: METHOD, transactionId: payment.id, paidAt: now };
    tx.update(contractRef, { ...paid, contractStatus: 'PAID', updatedAt: now });
    tx.set(db.doc(`payments/${contractId}`), paid, { merge: true });
    // A worker can still say the money didn't come; the next checkout then needs a new order.
    tx.update(orderRef, { recorded: true, paymentId: payment.id });
    return true;
  });
}
