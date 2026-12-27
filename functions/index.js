import { initializeApp } from 'firebase-admin/app';
import { FieldValue, getFirestore } from 'firebase-admin/firestore';
import { setGlobalOptions } from 'firebase-functions/v2';
import { HttpsError, onCall } from 'firebase-functions/v2/https';
import { defineSecret } from 'firebase-functions/params';
import { AppError, finishPayment, razorpay, startPayment } from './razorpay.js';
import { todayInIndia, understandJob } from './jobvoice.js';

initializeApp();
// maxInstances caps the bill if someone hammers these.
setGlobalOptions({ region: 'asia-south1', maxInstances: 5 });

const RAZORPAY_KEY_ID = defineSecret('RAZORPAY_KEY_ID');
const RAZORPAY_KEY_SECRET = defineSecret('RAZORPAY_KEY_SECRET');
const SARVAM_API_KEY = defineSecret('SARVAM_API_KEY');
const VOICE_CALLS_PER_DAY = 100;

const signedIn = (secrets, handler) =>
  onCall({ secrets }, async (request) => {
    if (!request.auth) throw new HttpsError('unauthenticated', 'Sign in first');
    try {
      return await handler(request.auth.uid, request.data ?? {});
    } catch (error) {
      if (error instanceof AppError) {
        console.warn(error.code, error.message);
        throw new HttpsError(error.code, error.message);
      }
      throw error;
    }
  });

const payments = [RAZORPAY_KEY_ID, RAZORPAY_KEY_SECRET];
const client = () => razorpay(RAZORPAY_KEY_ID.value(), RAZORPAY_KEY_SECRET.value());

export const startTestPayment = signedIn(payments, (uid, { contractId }) =>
  startPayment(getFirestore(), client(), RAZORPAY_KEY_ID.value(), uid, contractId));

export const finishTestPayment = signedIn(payments, async (uid, { contractId }) =>
  ({ paid: await finishPayment(getFirestore(), client(), uid, contractId) }));

export const understandJobVoice = signedIn([SARVAM_API_KEY], async (uid, data) => {
  const day = todayInIndia();
  const ref = getFirestore().doc(`voiceUsage/${uid}`);
  const usage = (await ref.get()).data();
  const used = usage?.day === day ? usage.calls : 0;
  if (used >= VOICE_CALLS_PER_DAY) throw new AppError('resource-exhausted', 'Daily voice limit reached');
  await ref.set({ day, calls: used ? FieldValue.increment(1) : 1 }, { merge: true });
  return understandJob(SARVAM_API_KEY.value(), data);
});
