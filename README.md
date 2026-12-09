# Assist Relay 2

Assist Relay 2 opens a voice assistant when you press and hold a Bluetooth headset control. It was written for LibrePods users whose headset gesture opens Android’s assistant settings or offers a different list of apps from the phone’s assistant button. [Original LibrePods issue](https://github.com/librepods-org/librepods/issues/868)

## Setup

1. Install Assist Relay 2 and select the voice assistant you want in Android’s default assistant settings.
2. Open Assist Relay 2 and tap **Test**. You can turn the confirmation chime on or off. If it plays through the phone speaker, increase the delay.
3. In LibrePods, assign **Digital Assistant** to the long press on the AirPod you want to use.
4. Hold the stem. If Android asks which app should handle the command, select **Assist Relay 2** and try it once. Once you have confirmed it works, you can make that choice permanent.

## How it works

The relay receives Android’s `ACTION_VOICE_COMMAND` and asks Android to open the system assistant using `ACTION_ASSIST`. It keeps its activity in the foreground until it sends that request. The optional chime plays independently. Its delay only affects when you hear it.

If Android cannot handle the assistant request, the relay tries the app under **Fallback app** (initially ChatGPT). Opening an app this way may take you to its home screen. **Last activation** records which request Android accepted or whether both failed. The relay does not need microphone permission.

## Compatibility

**Use root to open the assistant** is off by default. On a rooted phone, enabling this option sends `cmd voiceinteraction show` once per activation. The relay tries the standard Android route if the command fails or times out.

The original author tested the earlier root-based implementation on a Xiaomi 14 running Xiaomi.eu HyperOS 2.0.211.0. Results on other phones depend on the Android version and the assistant. The Galaxy S25 Ultra has yet to be verified on hardware.

The original setup video demonstrates the gesture with Redmi Buds 8 Lite. [Watch the setup video](https://youtube.com/shorts/gv2lz6SUI5s?feature=share)

<details>
<summary>Original Russian interface</summary>

<img width="360" alt="Original Assist Relay 2 settings in Russian" src="https://github.com/user-attachments/assets/15d7189e-fb37-4bb5-bab7-3ad104bc3ebe" />

</details>
