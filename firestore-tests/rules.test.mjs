// Security-rules tests for ../firestore.rules. Run: `npm test` (starts the Firestore emulator).
import { readFileSync } from 'node:fs';
import assert from 'node:assert/strict';
import {
  initializeTestEnvironment, assertSucceeds, assertFails,
} from '@firebase/rules-unit-testing';
import {
  doc, getDoc, setDoc, updateDoc, deleteDoc, runTransaction, collection, query, where, getDocs, orderBy, limit, serverTimestamp,
} from 'firebase/firestore';

const FARMER = 'farmer1';
const LABOURER = 'labourer1';
const OTHER = 'stranger';

let env;

const db = (uid) => env.authenticatedContext(uid).firestore();

async function seed(fn) {
  await env.withSecurityRulesDisabled(async (ctx) => fn(ctx.firestore()));
}

async function seedUsers(fs) {
  await setDoc(doc(fs, 'users', FARMER), { uid: FARMER, role: 'farmer', profileCompleted: true });
  await setDoc(doc(fs, 'users', LABOURER), { uid: LABOURER, role: 'labourer', profileCompleted: true });
  await setDoc(doc(fs, 'users', OTHER), { uid: OTHER, role: 'labourer', profileCompleted: true });
}

const openJob = { jobId: 'job1', farmerId: FARMER, status: 'OPEN', workersNeeded: 2, workersApplied: 0, wagePerDay: 500, durationDays: 3 };
const appId = `job1_${LABOURER}`;
const pendingApp = { applicationId: appId, jobId: 'job1', farmerId: FARMER, labourerId: LABOURER, status: 'PENDING' };

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-okalla',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
});
after(async () => env.cleanup());
beforeEach(async () => {
  await env.clearFirestore();
  await seed(seedUsers);
});

describe('users', () => {
  it('owner can create own user doc with a valid role', async () => {
    const fs = db('newbie');
    await assertSucceeds(setDoc(doc(fs, 'users', 'newbie'), { uid: 'newbie', role: 'farmer', profileCompleted: false }));
  });
  it('cannot read someone else\'s user doc (phone/FCM token)', async () => {
    await assertFails(getDoc(doc(db(OTHER), 'users', FARMER)));
  });
  it('cannot change own role after sign-up', async () => {
    await assertFails(updateDoc(doc(db(LABOURER), 'users', LABOURER), { role: 'farmer' }));
  });
  it('can mark profile completed and store FCM token', async () => {
    await assertSucceeds(updateDoc(doc(db(LABOURER), 'users', LABOURER), { profileCompleted: true, fcmToken: 't' }));
  });
});

describe('jobs', () => {
  it('feed query returns only open, upcoming jobs, soonest first, up to the limit', async () => {
    const day = (n) => new Date(Date.now() + n * 86400000);
    await seed(async (fs) => {
      const jobs = { past: [-2, 'OPEN'], filled: [1, 'FILLED'], later: [5, 'OPEN'], soon: [1, 'OPEN'], mid: [3, 'OPEN'] };
      for (const [id, [n, status]] of Object.entries(jobs)) {
        await setDoc(doc(fs, 'jobs', id), { ...openJob, jobId: id, status, jobDate: day(n) });
      }
    });
    const snap = await assertSucceeds(getDocs(query(collection(db(LABOURER), 'jobs'),
      where('status', '==', 'OPEN'), where('jobDate', '>=', day(0)), orderBy('jobDate'), limit(2))));
    assert.deepEqual(snap.docs.map((d) => d.id), ['soon', 'mid']);
  });
  it('farmer can post an OPEN job', async () => {
    await assertSucceeds(setDoc(doc(db(FARMER), 'jobs', 'j2'), { ...openJob, jobId: 'j2' }));
  });
  it('labourer cannot post a job', async () => {
    await assertFails(setDoc(doc(db(LABOURER), 'jobs', 'j3'), { ...openJob, jobId: 'j3', farmerId: LABOURER }));
  });
  it('farmer cannot change the wage after posting', async () => {
    await seed((fs) => setDoc(doc(fs, 'jobs', 'job1'), openJob));
    await assertFails(updateDoc(doc(db(FARMER), 'jobs', 'job1'), { wagePerDay: 1 }));
  });
  it('farmer can delete a job with no hires', async () => {
    await seed((fs) => setDoc(doc(fs, 'jobs', 'job1'), openJob));
    await assertSucceeds(deleteDoc(doc(db(FARMER), 'jobs', 'job1')));
  });
});

describe('applications', () => {
  beforeEach(async () => seed((fs) => setDoc(doc(fs, 'jobs', 'job1'), openJob)));

  it('labourer can apply once with the deterministic id (create-if-absent transaction)', async () => {
    const fs = db(LABOURER);
    await assertSucceeds(runTransaction(fs, async (tx) => {
      const ref = doc(fs, 'applications', appId);
      const snap = await tx.get(ref);
      if (!snap.exists()) tx.set(ref, pendingApp);
    }));
  });
  it('labourer cannot apply under a random id', async () => {
    await assertFails(setDoc(doc(db(LABOURER), 'applications', 'random'), { ...pendingApp, applicationId: 'random' }));
  });
  it('cannot apply to a filled job', async () => {
    await seed((fs) => updateDoc(doc(fs, 'jobs', 'job1'), { status: 'FILLED' }));
    await assertFails(setDoc(doc(db(LABOURER), 'applications', appId), pendingApp));
  });
  it('farmer applicant query (jobId + farmerId) is allowed; stranger query is not', async () => {
    await seed((fs) => setDoc(doc(fs, 'applications', appId), pendingApp));
    await assertSucceeds(getDocs(query(collection(db(FARMER), 'applications'),
      where('jobId', '==', 'job1'), where('farmerId', '==', FARMER))));
    await assertFails(getDocs(query(collection(db(OTHER), 'applications'), where('jobId', '==', 'job1'))));
  });
  it('labourer cannot accept their own application', async () => {
    await seed((fs) => setDoc(doc(fs, 'applications', appId), pendingApp));
    await assertFails(updateDoc(doc(db(LABOURER), 'applications', appId), { status: 'ACCEPTED' }));
  });
  it('labourer can withdraw while pending', async () => {
    await seed((fs) => setDoc(doc(fs, 'applications', appId), pendingApp));
    await assertSucceeds(updateDoc(doc(db(LABOURER), 'applications', appId), { status: 'WITHDRAWN' }));
  });
});

describe('accept -> contract -> payment flow', () => {
  beforeEach(async () => seed(async (fs) => {
    await setDoc(doc(fs, 'jobs', 'job1'), openJob);
    await setDoc(doc(fs, 'applications', appId), pendingApp);
  }));

  // Mirrors ApplicationRepositoryImpl.acceptApplication's transaction.
  const accept = (fs) => runTransaction(fs, async (tx) => {
    await tx.get(doc(fs, 'applications', appId));
    await tx.get(doc(fs, 'jobs', 'job1'));
    tx.update(doc(fs, 'applications', appId), { status: 'ACCEPTED', updatedAt: new Date() });
    tx.update(doc(fs, 'jobs', 'job1'), { workersApplied: 1 });
    tx.set(doc(fs, 'contracts', appId), {
      contractId: appId, jobId: 'job1', farmerId: FARMER, labourerId: LABOURER,
      agreedWage: 500, durationDays: 3, totalAmount: 1500, contractStatus: 'ACTIVE',
    });
  });

  it('farmer accept transaction creates the contract', async () => {
    await assertSucceeds(accept(db(FARMER)));
  });

  it('a contract cannot be created without an accepted application', async () => {
    await assertFails(setDoc(doc(db(FARMER), 'contracts', appId), {
      contractId: appId, farmerId: FARMER, labourerId: LABOURER, contractStatus: 'ACTIVE', totalAmount: 1500,
    }));
  });

  it('full happy path: request -> approve -> mark paid (UPI) -> labourer confirms', async () => {
    await assertSucceeds(accept(db(FARMER)));
    const c = (uid) => doc(db(uid), 'contracts', appId);

    await assertSucceeds(updateDoc(c(LABOURER), { contractStatus: 'COMPLETION_REQUESTED', labourerCompletionRequested: true }));

    const fFs = db(FARMER);
    await assertSucceeds(runTransaction(fFs, async (tx) => {
      await tx.get(doc(fFs, 'contracts', appId));
      tx.update(doc(fFs, 'contracts', appId), { contractStatus: 'PAYMENT_PENDING', farmerApproved: true, paymentStatus: 'PENDING' });
      tx.set(doc(fFs, 'payments', appId), {
        paymentId: appId, contractId: appId, farmerId: FARMER, labourerId: LABOURER, amount: 1500, paymentStatus: 'PENDING',
      });
    }));

    await assertSucceeds(runTransaction(fFs, async (tx) => {
      await tx.get(doc(fFs, 'contracts', appId));
      tx.update(doc(fFs, 'contracts', appId), { contractStatus: 'PAID', paymentStatus: 'MARKED_PAID', paymentMethod: 'UPI', transactionId: '123' });
      tx.set(doc(fFs, 'payments', appId), { paymentStatus: 'MARKED_PAID', paymentMethod: 'UPI', transactionId: '123' }, { merge: true });
    }));

    const lFs = db(LABOURER);
    await assertSucceeds(runTransaction(lFs, async (tx) => {
      await tx.get(doc(lFs, 'contracts', appId));
      tx.update(doc(lFs, 'contracts', appId), { contractStatus: 'COMPLETED', paymentStatus: 'CONFIRMED', labourerConfirmedCompleted: true });
      tx.set(doc(lFs, 'payments', appId), { paymentStatus: 'CONFIRMED' }, { merge: true });
    }));
  });

  it('farmer cannot skip straight to COMPLETED or mark paid before approval', async () => {
    await assertSucceeds(accept(db(FARMER)));
    await assertFails(updateDoc(doc(db(FARMER), 'contracts', appId), { contractStatus: 'COMPLETED' }));
    await assertFails(updateDoc(doc(db(FARMER), 'contracts', appId), { contractStatus: 'PAID', paymentStatus: 'MARKED_PAID', paymentMethod: 'CASH' }));
  });

  it('nobody can change the contract amount', async () => {
    await assertSucceeds(accept(db(FARMER)));
    await assertFails(updateDoc(doc(db(LABOURER), 'contracts', appId), { contractStatus: 'COMPLETION_REQUESTED', totalAmount: 99999 }));
  });

  it('strangers cannot read the contract', async () => {
    await assertSucceeds(accept(db(FARMER)));
    await assertFails(getDoc(doc(db(OTHER), 'contracts', appId)));
  });
});

describe('reviews', () => {
  const contract = { contractId: appId, farmerId: FARMER, labourerId: LABOURER, contractStatus: 'COMPLETED' };
  const review = (from, to, extra = {}) => ({
    contractId: appId, reviewerId: from, targetId: to, rating: 5, comment: 'Good', unpaid: false, createdAt: serverTimestamp(), ...extra,
  });
  const send = (uid, data, id = `${appId}_${uid}`) => setDoc(doc(db(uid), 'reviews', id), data);
  beforeEach(async () => seed((fs) => setDoc(doc(fs, 'contracts', appId), contract)));

  it('both sides can review each other once, and nobody can edit a review', async () => {
    await assertSucceeds(send(FARMER, review(FARMER, LABOURER)));
    await assertSucceeds(send(LABOURER, review(LABOURER, FARMER)));
    await assertFails(send(FARMER, review(FARMER, LABOURER, { rating: 1 })));
    await assertFails(send(FARMER, review(FARMER, LABOURER), 'second'));
  });
  it('no review before the contract is completed', async () => {
    await seed((fs) => updateDoc(doc(fs, 'contracts', appId), { contractStatus: 'PAID' }));
    await assertFails(send(LABOURER, review(LABOURER, FARMER)));
  });
  it('strangers cannot review, and a party cannot rate themselves or a third person', async () => {
    await assertFails(send(OTHER, review(OTHER, FARMER)));
    await assertFails(send(FARMER, review(FARMER, FARMER)));
    await assertFails(send(FARMER, review(FARMER, OTHER)));
  });
  it('rating must be 1-5, comment at most 300 characters, time set by the server', async () => {
    await assertFails(send(FARMER, review(FARMER, LABOURER, { rating: 6 })));
    await assertFails(send(FARMER, review(FARMER, LABOURER, { comment: 'x'.repeat(301) })));
    await assertFails(send(FARMER, review(FARMER, LABOURER, { createdAt: new Date(2030, 0, 1) })));
  });
  describe('farmer has not paid', () => {
    const daysAgo = (n) => new Date(Date.now() - n * 86400000);
    const overdue = { ...contract, contractStatus: 'PAYMENT_PENDING', workDoneAt: daysAgo(8), jobDate: daysAgo(12), durationDays: 3 };
    const seedContract = (extra = {}) => seed((fs) => setDoc(doc(fs, 'contracts', appId), { ...overdue, ...extra }));
    const unpaid = review(LABOURER, FARMER, { rating: 1, unpaid: true });

    for (const contractStatus of ['PAYMENT_PENDING', 'COMPLETION_REQUESTED', 'ACTIVE']) {
      it(`labourer can review after the wait (${contractStatus}), marked unpaid`, async () => {
        await seedContract({ contractStatus });
        await assertFails(send(LABOURER, { ...unpaid, unpaid: false }));
        await assertSucceeds(send(LABOURER, unpaid));
      });
    }
    it('not before 7 days from the request, nor 7 days from the last day of the job', async () => {
      await seedContract({ workDoneAt: daysAgo(6) });
      await assertFails(send(LABOURER, unpaid));
      await seedContract({ jobDate: daysAgo(9) });
      await assertFails(send(LABOURER, unpaid));
      await seedContract({ workDoneAt: null });
      await assertFails(send(LABOURER, unpaid));
    });
    it('not once paid, and never by the farmer', async () => {
      await assertFails(send(LABOURER, unpaid));
      await seedContract({ contractStatus: 'PAID' });
      await assertFails(send(LABOURER, unpaid));
      await seedContract();
      await assertFails(send(FARMER, review(FARMER, LABOURER, { unpaid: true })));
    });
    it('the clock starts at the first request, in server time, and nobody can move it', async () => {
      await seedContract({ contractStatus: 'ACTIVE', workDoneAt: null });
      const c = (uid) => doc(db(uid), 'contracts', appId);
      const request = { contractStatus: 'COMPLETION_REQUESTED' };
      await assertFails(updateDoc(c(LABOURER), { ...request, workDoneAt: daysAgo(30) }));
      await assertSucceeds(updateDoc(c(LABOURER), { ...request, workDoneAt: serverTimestamp() }));
      await assertFails(updateDoc(c(FARMER), { contractStatus: 'ACTIVE', workDoneAt: null }));
      await assertFails(updateDoc(c(FARMER), { contractStatus: 'ACTIVE', jobDate: new Date(2040, 0, 1) }));
      await assertSucceeds(updateDoc(c(FARMER), { contractStatus: 'ACTIVE', completionRequestedAt: null }));
      await assertFails(updateDoc(c(LABOURER), { ...request, workDoneAt: serverTimestamp() }));
      await assertSucceeds(updateDoc(c(LABOURER), request));
    });
    // Mirrors ContractRepositoryImpl.confirmPaymentReceived's transaction.
    for (const hasReview of [true, false]) {
      it(`confirming payment works ${hasReview ? 'and removes the unpaid review' : 'without a review'}; then rate normally`, async () => {
        await seedContract();
        if (hasReview) await assertSucceeds(send(LABOURER, unpaid));
        await seedContract({ contractStatus: 'PAID' });
        const fs = db(LABOURER);
        await assertSucceeds(runTransaction(fs, async (tx) => {
          const r = await tx.get(doc(fs, 'reviews', `${appId}_${LABOURER}`));
          if (r.exists() && r.data().unpaid) tx.delete(r.ref);
          tx.update(doc(fs, 'contracts', appId), { contractStatus: 'COMPLETED', paymentStatus: 'CONFIRMED' });
        }));
        await assertSucceeds(send(LABOURER, review(LABOURER, FARMER)));
      });
    }
  });
  it('anyone signed in can list reviews about a user; only the author can delete one', async () => {
    await send(FARMER, review(FARMER, LABOURER));
    const snap = await assertSucceeds(getDocs(query(collection(db(OTHER), 'reviews'),
      where('targetId', '==', LABOURER), orderBy('createdAt', 'desc'), limit(20))));
    assert.equal(snap.size, 1);
    await assertFails(deleteDoc(doc(db(LABOURER), 'reviews', `${appId}_${FARMER}`)));
    await assertSucceeds(deleteDoc(doc(db(FARMER), 'reviews', `${appId}_${FARMER}`)));
  });
});

describe('reports', () => {
  const report = (targetType, targetId, extra = {}) => ({
    targetType, targetId, reporterId: LABOURER, reason: 'FRAUD', details: '', createdAt: serverTimestamp(), ...extra,
  });
  const send = (uid, r) => setDoc(doc(db(uid), 'reports', `${r.targetType}_${r.targetId}_${uid}`), r);
  beforeEach(async () => seed(async (fs) => {
    await setDoc(doc(fs, 'jobs', 'job1'), openJob);
    await setDoc(doc(fs, 'reviews', 'r1'), { reviewerId: FARMER, targetId: LABOURER, rating: 1 });
  }));

  for (const [type, id] of [['job', 'job1'], ['user', FARMER], ['review', 'r1']]) {
    it(`can report a ${type}, and send it again`, async () => {
      await assertSucceeds(send(LABOURER, report(type, id)));
      await assertSucceeds(send(LABOURER, report(type, id, { reason: 'OTHER', details: 'more' })));
      await assertFails(send(LABOURER, report(type, 'missing')));
    });
  }
  it('cannot report as someone else, yourself, an unknown type or reason, or with long details', async () => {
    await assertFails(send(OTHER, report('job', 'job1')));
    await assertFails(send(LABOURER, report('user', LABOURER)));
    await assertFails(send(LABOURER, report('contract', 'job1')));
    await assertFails(send(LABOURER, report('job', 'job1', { reason: 'BORED' })));
    await assertFails(send(LABOURER, report('job', 'job1', { details: 'x'.repeat(301) })));
  });
  it('only the reporter can find or delete a report, not the person reported', async () => {
    await send(LABOURER, report('user', FARMER));
    await assertFails(getDoc(doc(db(FARMER), 'reports', `user_${FARMER}_${LABOURER}`)));
    await assertFails(getDocs(query(collection(db(FARMER), 'reports'), where('targetId', '==', FARMER))));
    const mine = await assertSucceeds(getDocs(query(collection(db(LABOURER), 'reports'), where('reporterId', '==', LABOURER))));
    await assertSucceeds(deleteDoc(mine.docs[0].ref));
  });
});

describe('blocks', () => {
  const block = (from, to) => setDoc(doc(db(from), 'blocks', `${from}_${to}`), {
    blockerId: from, blockedId: to, blockedName: 'X', createdAt: serverTimestamp(),
  });
  const apply = () => setDoc(doc(db(LABOURER), 'applications', appId), pendingApp);
  const decide = (status) => updateDoc(doc(db(FARMER), 'applications', appId), { status });
  const alert = (from, to) => setDoc(doc(db(from), 'notifications', 'n1'), {
    recipientId: to, senderId: from, title: 't', message: 'm', read: false,
  });
  beforeEach(async () => seed((fs) => setDoc(doc(fs, 'jobs', 'job1'), openJob)));

  for (const [from, to] of [[FARMER, LABOURER], [LABOURER, FARMER]]) {
    it(`${from} blocking ${to} stops applying and hiring until unblocked`, async () => {
      await assertSucceeds(block(from, to));
      await assertFails(apply());
      await seed((fs) => setDoc(doc(fs, 'applications', appId), pendingApp));
      await assertFails(decide('ACCEPTED'));
      await assertSucceeds(deleteDoc(doc(db(from), 'blocks', `${from}_${to}`)));
      await assertSucceeds(decide('ACCEPTED'));
    });
  }
  it('a pending application can still be rejected after a block', async () => {
    await seed((fs) => setDoc(doc(fs, 'applications', appId), pendingApp));
    await block(FARMER, LABOURER);
    await assertSucceeds(decide('REJECTED'));
  });
  it('someone blocked cannot send alerts to the person who blocked them', async () => {
    await block(FARMER, LABOURER);
    await assertFails(alert(LABOURER, FARMER));
    await assertSucceeds(alert(FARMER, LABOURER));
  });
  it('an existing contract carries on after a block', async () => {
    await seed((fs) => setDoc(doc(fs, 'contracts', appId), {
      contractId: appId, farmerId: FARMER, labourerId: LABOURER, contractStatus: 'PAYMENT_PENDING',
    }));
    await block(LABOURER, FARMER);
    await assertSucceeds(updateDoc(doc(db(FARMER), 'contracts', appId), { contractStatus: 'PAID', paymentStatus: 'MARKED_PAID', paymentMethod: 'CASH' }));
  });
  it('a block is private: only the blocker can list or remove it, or create it', async () => {
    await block(FARMER, LABOURER);
    const snap = await assertSucceeds(getDocs(query(collection(db(FARMER), 'blocks'), where('blockerId', '==', FARMER))));
    assert.equal(snap.size, 1);
    const seen = (uid) => doc(db(uid), 'blocks', `${FARMER}_${LABOURER}`);
    await assertFails(getDoc(seen(LABOURER)));
    await assertFails(getDocs(query(collection(db(LABOURER), 'blocks'), where('blockedId', '==', LABOURER))));
    await assertFails(deleteDoc(seen(LABOURER)));
    await assertFails(setDoc(doc(db(OTHER), 'blocks', `${LABOURER}_${FARMER}`), {
      blockerId: LABOURER, blockedId: FARMER, blockedName: 'X', createdAt: serverTimestamp(),
    }));
    await assertFails(block(FARMER, FARMER));
  });
});

describe('notifications', () => {
  it('can create a notification as yourself, recipient can read and mark it read', async () => {
    await assertSucceeds(setDoc(doc(db(LABOURER), 'notifications', 'n1'), {
      notificationId: 'n1', recipientId: FARMER, senderId: LABOURER, type: 'APPLICATION_RECEIVED',
      title: 't', message: 'm', read: false,
    }));
    await assertSucceeds(getDoc(doc(db(FARMER), 'notifications', 'n1')));
    await assertSucceeds(updateDoc(doc(db(FARMER), 'notifications', 'n1'), { read: true }));
    await assertFails(getDoc(doc(db(OTHER), 'notifications', 'n1')));
  });
  it('cannot spoof the sender', async () => {
    await assertFails(setDoc(doc(db(OTHER), 'notifications', 'n2'), {
      recipientId: FARMER, senderId: LABOURER, title: 't', message: 'm', read: false,
    }));
  });
});

describe('account deletion', () => {
  beforeEach(async () => seed(async (fs) => {
    await setDoc(doc(fs, 'labourers', LABOURER), { uid: LABOURER, name: 'L' });
    await setDoc(doc(fs, 'farmers', FARMER), { uid: FARMER, name: 'F' });
    await setDoc(doc(fs, 'jobs', 'job1'), openJob);
    await setDoc(doc(fs, 'applications', appId), pendingApp);
    await setDoc(doc(fs, 'notifications', 'n1'), { recipientId: LABOURER, senderId: FARMER, read: false });
  }));

  it('a user can delete their own user doc, profile, applications and alerts', async () => {
    const fs = db(LABOURER);
    await assertSucceeds(deleteDoc(doc(fs, 'applications', appId)));
    await assertSucceeds(deleteDoc(doc(fs, 'notifications', 'n1')));
    await assertSucceeds(deleteDoc(doc(fs, 'labourers', LABOURER)));
    await assertSucceeds(deleteDoc(doc(fs, 'users', LABOURER)));
  });

  it('the farmer side can delete applications received and jobs with no hires', async () => {
    const fs = db(FARMER);
    await assertSucceeds(deleteDoc(doc(fs, 'applications', appId)));
    await assertSucceeds(deleteDoc(doc(fs, 'jobs', 'job1')));
    await assertSucceeds(deleteDoc(doc(fs, 'farmers', FARMER)));
  });

  it('nobody can delete someone else\'s data', async () => {
    const fs = db(OTHER);
    await assertFails(deleteDoc(doc(fs, 'users', LABOURER)));
    await assertFails(deleteDoc(doc(fs, 'labourers', LABOURER)));
    await assertFails(deleteDoc(doc(fs, 'applications', appId)));
    await assertFails(deleteDoc(doc(fs, 'notifications', 'n1')));
  });

  it('jobs with hired workers cannot be deleted, only cancelled', async () => {
    await seed((fs) => updateDoc(doc(fs, 'jobs', 'job1'), { workersApplied: 1 }));
    await assertFails(deleteDoc(doc(db(FARMER), 'jobs', 'job1')));
    await assertSucceeds(updateDoc(doc(db(FARMER), 'jobs', 'job1'), { status: 'CANCELLED' }));
  });

  it('contracts stay: neither party can delete one', async () => {
    await seed((fs) => setDoc(doc(fs, 'contracts', appId), {
      contractId: appId, farmerId: FARMER, labourerId: LABOURER, contractStatus: 'COMPLETED',
    }));
    await assertFails(deleteDoc(doc(db(LABOURER), 'contracts', appId)));
    await assertFails(deleteDoc(doc(db(FARMER), 'contracts', appId)));
  });
});
