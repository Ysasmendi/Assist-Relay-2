# Assist Relay 2

Assist Relay 2 opens a voice assistant when you press and hold a Bluetooth headset control. It was written for LibrePods users whose headset gesture opens Android’s assistant settings or offers a different list of apps from the phone’s assistant button. [Original LibrePods issue](https://github.com/librepods-org/librepods/issues/868)

## Setup

1. Install Assist Relay 2 and select the voice assistant you want in Android’s default assistant settings.
2. Open Assist Relay 2 and tap **Test**. You can turn the confirmation chime on or off. If it plays through the phone speaker, increase the delay.
3. In LibrePods, assign **Digital Assistant** to the long press on the AirPod you want to use.
4. Hold the stem. If Android asks which app should handle the command, select **Assist Relay 2** and try it once. Once you have confirmed it works, you can make that choice permanent.

## How it works

The relay receives Android’s `ACTION_VOICE_COMMAND` and optionally plays a short chime. It requests root to run `cmd voiceinteraction show`, which asks Android to show the system voice assistant. It retries on failure and sends a follow-up command after 400 ms.

If the root commands fail, the relay tries Android’s standard `ACTION_ASSIST` action. If Android cannot launch that action, the relay opens the app selected under **Fallback app**. The initial selection is ChatGPT. Opening an app this way may take you to its home screen.

## Compatibility

The original author reports testing on a rooted Xiaomi 14 running Xiaomi.eu HyperOS 2.0.211.0. The fallback behavior depends on the phone, Android version and assistant. Operation on a Galaxy S25 Ultra has yet to be verified.

The original setup video demonstrates the gesture with Redmi Buds 8 Lite. [Watch the setup video](https://youtube.com/shorts/gv2lz6SUI5s?feature=share)

<details>
<summary>Original Russian interface</summary>

<img width="360" alt="Original Assist Relay 2 settings in Russian" src="https://github.com/user-attachments/assets/15d7189e-fb37-4bb5-bab7-3ad104bc3ebe" />

</details>
