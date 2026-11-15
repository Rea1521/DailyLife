// Where the API lives. Set EXPO_PUBLIC_API_URL in a .env file:
//   development: http://<your computer's Wi-Fi IP>:8090/api/v1  (the phone cannot reach "localhost")
//   production:  https://<your-api-service>.onrender.com/api/v1
export const API_URL: string = (process.env.EXPO_PUBLIC_API_URL ?? 'http://10.0.2.2:8090/api/v1').replace(/\/$/, '');
