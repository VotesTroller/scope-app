import { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.scope.app',
  appName: 'Scope',
  webDir: 'dist',
  server: {
    // 🛑 CRITICAL: This scheme allows the app to load local files/images properly on Android 10+.
    // Without this, the WebView will block local assets from rendering.
    androidScheme: 'https'
  },
  plugins: {
    LocalNotifications: {
      smallIcon: "notification_icon", // Must match the filename in android/app/src/main/res/drawable
      iconColor: "#488AFF",
      sound: "beep.wav",
    },
    GoogleAuth: {
      scopes: [
        'profile',
        'email',
        'https://www.googleapis.com/auth/drive.appdata'
      ],
      // Required for Google Sign-In to work securely on Android
      serverClientId: '221260963346-du8d160s6vndpn6fc5rhg5r3ffqcdpvj.apps.googleusercontent.com',
      forceCodeForRefreshToken: true,
    }
  }
};

export default config;
