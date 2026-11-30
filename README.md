# OMI
The goal of this project is to create an improved hearing aid app for people with hearing impairments. The app will allow the user to identify different sources of sound within environmental noise and will allow the user to change the volume of each of these sources individually. This allows the user to make the sounds they care about more prominent, and the sounds they do not care about less prominent. Read the [final report](https://docs.google.com/document/d/1KRORolaZvICfonQgA12NEc-RmsafZDbV/edit?usp=sharing&ouid=114710902153665012163&rtpof=true&sd=true) for more information.
## Technologies
There are two components of this app: An android app and a backend server.

### Android App
- Language: Kotlin v2.2.10
- Libraries
  - agp v9.3.2
  - coreKtx v1.10.1
  - junit v4.13.2
  - junitVersion v1.1.5
  - espressoCore v3.5.1
  - lifecycleRuntimeKtx v2.6.1
  - activityCompose v1.8.0
  - composeBom v2026.02.01
  - tensorflowLiteTaskAudio v0.4.4
  - onnxruntime v1.20.0

### Backend Server
- Language: Python v3.10.18
- Libraries
  - braceexpand v0.1.7
  - fastapi v0.88.0
  - ftfy v6.1.1
  - h5py v3.8.0
  - librosa v0.10.0.post2
  - lightning v2.0.0
  - lightning-cloud v0.5.33
  - numpy v1.23.5
  - pandas v1.5.3
  - pydantic v1.10.7
  - pyyaml v6.0
  - setuptools v65.6.3
  - torch v1.13.1
  - torchaudio v0.13.1
  - torchlibrosa v0.1.0
  - torchvision v0.14.1
  - transformers v4.28.1
  - uvicorn v0.21.1
  - webdataset v0.2.48
  - wget v3.2

## Application Operation
The emulator fails to recognise audio due to the inactive status on the Microphone. The emulator's microphone does not work. 
Therefore, the use of a physical android device is required which must be connected to the machine. The application must be run on an android device.

## Frontend Setup
Clone the repository:
```bash
git clone https://github.com/uoa-compsci399-s2-2026-asma/team-33-project && \
cd team-33-project
```
### Android Studio
To run the frontend you need to download [Android Studio](https://developer.android.com/studio). Follow the installation instructions and open the project in Android Studio.
### Environment
You need to place a .env file in the root of the project. The .env file should contain a single key 'ADDRESS' which is set to the URL of the websocket endpoint defined in the backend. The path to the endpoint is /audio_transfer. So depending on the IP address and the port the backend is running on, you should run from the project root:
- On macOS/Linux/Powershell
    ```bash
    echo "ADDRESS=ws://<IP>:<port>/audio_transfer" > .env
    ```
- On CMD
    ```cmd
    echo ADDRESS=ws://<IP>:<port>/audio_transfer > .env
    ```
### Android Device
You need to connect your android phone with android studio to test the app. To connect android phone with Android studio, set android phone into developer mode by tapping build number 7 times (note: you must enable Developer Options and USB Debugging on your phone). Then connect device to computer with a wire. Make sure to allow USB debugging when prompted. Then on Android studio, in the device menu, the connected phone should now show up as an option. Select connected phone, then run app and the app should pop up on the phone.

## Backend Setup
Clone the repository:
```bash
git clone https://github.com/uoa-compsci399-s2-2026-asma/team-33-project && \
cd team-33-project/backend/AudioSep && \
```
To run the backend you need uv. Here's the command to install it:
- On macOS/Linux:
    ```bash
    curl -LsSf https://astral.sh/uv/install.sh | sh
    ```
- On Windows:
    ```
    powershell -ExecutionPolicy ByPass -c "irm https:// astral.sh/uv/install.ps1 | iex"
    ```
These commands come straight from the [uv docs](https://docs.astral.sh/uv/#installation).

Download the two AudioSep model weights files from [here](https://huggingface.co/spaces/Audio-AGI/AudioSep/resolve/main/checkpoint/music_speech_audioset_epoch_15_esc_89.98.pt?download=true) and [here](https://huggingface.co/spaces/Audio-AGI/AudioSep/resolve/main/checkpoint/audiosep_base_4M_steps.ckpt?download=true) and place them in the 'backend/AudioSep/checkpoint/' folder.

To run the backend:
```bash
uv run uvicorn server:app
```
To specify the host and port:
```bash
uv run uvicorn server:app --host <host> --port <port>
```
## Future Plans
- Model Optimisation and Training: Future iterations should explore dedicated low latency models or custom trained architectures capable of handling arbitrary audio source separation over brief time windows.
- Advanced Personalisation: Enhance the UI with customisable volume presets and expand classification capabilities to support personalised voice/sound identification (e.g., recognising specific family members)
## Acknowledgements
- Chessie Egan: Our project client came up with the idea for this project and has guided us with her vision and subject matter knowledge.
- Chessie's friend An: Gave us insight on how we could build this project and solve some challenging issues.# team-33-project
COMPSCI 399 project repository for Team 33 - MTCLL
