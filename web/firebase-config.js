// Firebase Console > Project settings > General > Your apps > Web app.
// Replace REPLACE_WITH_WEB_APP_ID with the appId from the registered web app.
export const firebaseConfig = {
  apiKey: "AIzaSyAut4uTI-S4X0NRKZYICPSowFfk8gq6wtU",
  authDomain: "dacs3-6315798b.firebaseapp.com",
  projectId: "dacs3-6315798b",
  storageBucket: "dacs3-6315798b.firebasestorage.app",
  messagingSenderId: "657797080256",
  appId: "REPLACE_WITH_WEB_APP_ID"
};

export const isFirebaseConfigured = !firebaseConfig.appId.startsWith("REPLACE_");
