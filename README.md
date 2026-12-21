# Fable Android

Fable is a native Android Telegram client UI backed by TDLib's JSON interface. It includes phone/code/password/email sign-in, a live chat list, chat history and text message sending.

## Configure Telegram API credentials

Create an application at [my.telegram.org](https://my.telegram.org) and add the values to `~/.gradle/gradle.properties` (do not commit credentials):

```properties
tdlibApiId=YOUR_API_ID
tdlibApiHash=YOUR_API_HASH
```

Then open the project in Android Studio and run the `app` configuration. The app uses the TDLib database in its private app storage.

## Native libraries

The four `app/src/main/jniLibs/<abi>/libtdjson.so` files are from the `tdlib-android-json-v1.8.72` release of [u-yadav/tdlib](https://github.com/u-yadav/tdlib/releases/tag/tdlib-android-json-v1.8.72). They support `arm64-v8a`, `armeabi-v7a`, `x86`, and `x86_64`. This is an unofficial third-party TDLib build; review that project's license and compatibility notes before distribution.