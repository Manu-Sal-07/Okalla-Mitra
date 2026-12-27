import assert from 'node:assert/strict';
import test from 'node:test';
import { clean, todayInIndia, understandJob } from './jobvoice.js';
import { finishPayment, paiseDue, razorpay, startPayment } from './razorpay.js';

const KEY = 'rzp_test_abc';

/** Just enough of Firestore for these functions. */
function fakeDb(docs) {
  const ref = (path) => ({
    path,
    get: async () => ({ data: () => docs[path] && { ...docs[path] } }),
    set: async (value) => { docs[path] = value; }
  });
  return {
    docs,
    doc: ref,
    runTransaction: (run) => run({
      get: (r) => r.get(),
      update: (r, value) => { docs[r.path] = { ...docs[r.path], ...value }; },
      set: (r, value) => { docs[r.path] = { ...docs[r.path], ...value }; }
    })
  };
}

const contract = { farmerId: 'farmer', labourerId: 'worker', contractStatus: 'PAYMENT_PENDING', totalAmount: 4000, agreedWage: 800, durationDays: 5 };
const setup = (over = {}) => {
  const db = fakeDb({ 'contracts/c1': { ...contract, ...over } });
  let orders = 0;
  const rzp = { payment: null, createOrder: async () => ({ id: `order_${++orders}` }), paidWith: async () => rzp.payment };
  return { db, rzp };
};

test('live Razorpay keys are refused', () => {
  assert.throws(() => razorpay('rzp_live_abc', 's'), /test keys/);
});

test('amount due comes from the contract, with old contracts worked out from the wage', () => {
  assert.equal(paiseDue(contract), 400000);
  assert.equal(paiseDue({ ...contract, totalAmount: 0 }), 400000);
});

test('an unpaid order changes nothing; a paid one marks the contract paid once', async () => {
  const { db, rzp } = setup();
  const first = await startPayment(db, rzp, KEY, 'farmer', 'c1');
  assert.deepEqual(first, { paid: false, orderId: 'order_1', amount: 400000, keyId: KEY });
  assert.equal((await startPayment(db, rzp, KEY, 'farmer', 'c1')).orderId, 'order_1', 'reopening reuses the order');
  assert.equal(await finishPayment(db, rzp, 'farmer', 'c1'), false);
  assert.equal(db.docs['contracts/c1'].contractStatus, 'PAYMENT_PENDING');

  rzp.payment = { id: 'pay_1', amount: 400000 };
  assert.deepEqual(await startPayment(db, rzp, KEY, 'farmer', 'c1'), { paid: true }, 'paid while the app was closed');
  assert.equal(db.docs['contracts/c1'].contractStatus, 'PAID');
  assert.equal(db.docs['contracts/c1'].paymentMethod, 'RAZORPAY_TEST');
  assert.equal(db.docs['payments/c1'].transactionId, 'pay_1');
});

test('after the worker says nothing arrived, the old payment is not counted again', async () => {
  const { db, rzp } = setup();
  await startPayment(db, rzp, KEY, 'farmer', 'c1');
  rzp.payment = { id: 'pay_1', amount: 400000 };
  await finishPayment(db, rzp, 'farmer', 'c1');
  db.docs['contracts/c1'].contractStatus = 'PAYMENT_PENDING';
  const again = await startPayment(db, rzp, KEY, 'farmer', 'c1');
  assert.equal(again.paid, false);
  assert.equal(again.orderId, 'order_2');
});

test('wrong amount, wrong person and wrong state are refused', async () => {
  const { db, rzp } = setup();
  await startPayment(db, rzp, KEY, 'farmer', 'c1');
  rzp.payment = { id: 'pay_1', amount: 100 };
  assert.equal(await finishPayment(db, rzp, 'farmer', 'c1'), false);
  await assert.rejects(startPayment(db, rzp, KEY, 'worker', 'c1'), { code: 'permission-denied' });
  await assert.rejects(startPayment(db, rzp, KEY, 'farmer', '../users/x'), { code: 'invalid-argument' });
  const early = setup({ contractStatus: 'ACTIVE' });
  await assert.rejects(startPayment(early.db, early.rzp, KEY, 'farmer', 'c1'), { code: 'failed-precondition' });
});

test('voice: values the form would reject are dropped', () => {
  const got = clean({ category: 'Cooking', workers: 0, date: '2026-12-01', days: 2.5, wage: 99999, title: ' ', details: 'ಊಟ ಇದೆ' }, '2026-12-27');
  assert.deepEqual(got, { category: null, workers: null, date: null, days: null, wage: null, title: null, details: 'ಊಟ ಇದೆ' });
  assert.equal(clean({ date: '2026-12-28' }, '2026-12-27').date, '2026-12-28');
});

test('voice: today is counted in Indian time', () => {
  assert.equal(todayInIndia(new Date('2026-12-26T19:00:00Z')), '2026-12-27');
});

test('voice: sends the question asked and reads the answer', async () => {
  let sent;
  const reply = { category: null, workers: null, date: null, days: null, wage: 600, title: null, details: null };
  const fetchFn = async (url, options) => {
    sent = JSON.parse(options.body).messages[0].content;
    return { ok: true, json: async () => ({ choices: [{ message: { content: JSON.stringify(reply) } }] }) };
  };
  const got = await understandJob('k', { text: 'ಆರು ನೂರು', asked: 'wage', known: { workers: 5 }, language: 'kn' }, fetchFn, '2026-12-27');
  assert.equal(got.wage, 600);
  assert.match(sent, /Question just asked: wage/);
  assert.match(sent, /"workers":5/);
  await assert.rejects(understandJob('k', { text: ' ' }, fetchFn), { code: 'invalid-argument' });
  await assert.rejects(understandJob('k', { text: 'x' }, async () => ({ ok: true, json: async () => ({}) })), { code: 'unavailable' });
});
