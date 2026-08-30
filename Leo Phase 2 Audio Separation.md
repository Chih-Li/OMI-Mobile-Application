# Audio Separation

## Model

The prime audio separation model candidate during the planning phase, [AudioSep](https://github.com/audio-agi/audiosep), has been deemed to be too demanding computationally to feasibly run on a mobile device. Therefore, we must seek an alternative model that fulfills both of the following qualities:

- Is lightweight enough to run locally on a mobile device
- Can separate a wide range of audio events

Unfortunately, there is no publicly available pre-trained "plug and play" separation model that fulfills both of these qualities. Therefore, the team and client need to agree on an alternative approach, three of which can be found at the end of this section.

For this phase, in the interest in the creation of a working prototype as fast as possible, we will use [Conv-TasNet](https://github.com/JusperLee/Conv-TasNet) as a placeholder. Instead of training a model from scratch, we will utilise a pre-trained model from the open-source [Asteroid](https://github.com/asteroid-team/asteroid) library. This model is trained specifically for speech de-noising, and is not fit as a *final* separation model, but will suffice for the time being.

## Preparation

Here are the steps taken to prepare the pre-trained Conv-TasNet model:

1. **Load a Pretrained Audio Separation Model.** The exact pretrained model we will be loading is `mpariente/ConvTasNet_Libri1Mix_enhsingle_8k`.
2. **Export the Model to ONNX Format.** ONNX (Open Neural Network Exchange) acts as a bridge. It transforms the initial PyTorch code into a standardised format that non-Python platforms (such as Kotlin) can understand.
3. **Quantise the model to INT8.** The model stores weights as 32-bit floats (FP32) by default. By compressing these weights into 8-bit integers (INT8) instead, we drastically cut its memory footprint allowing for greater efficiency.

The following is the Python script used for the model preparation (with assistance from AI)

    import torch

    # 1. Patch torch.load to bypass the PyTorch strict weights_only check
    _original_torch_load = torch.load
    def _patched_torch_load(*args, **kwargs):
        kwargs['weights_only'] = False
        return _original_torch_load(*args, **kwargs)
    torch.load = _patched_torch_load

    from asteroid.models import ConvTasNet
    from onnxruntime.quantization import quantize_dynamic, QuantType

    # 2. Load the Libri1Mix Speech Enhancement Model (8kHz)
    model = ConvTasNet.from_pretrained("mpariente/ConvTasNet_Libri1Mix_enhsingle_8k")
    model.eval()

    # 3. Dummy Input (1 batch, 8000 samples for 8kHz audio)
    dummy_input = torch.randn(1, 8000)

    # 4. Export to ONNX using legacy TorchScript exporter
    torch.onnx.export(
        model,
        dummy_input,
        "conv_tasnet_enhsingle_8k.onnx",
        export_params=True,
        opset_version=14,
        input_names=["input"],
        output_names=["output"],
        dynamo=False
    )

    # 5. Quantize to INT8 for Android
    quantize_dynamic(
        model_input="conv_tasnet_enhsingle_8k.onnx",
        model_output="conv_tasnet_enhsingle_8k_quantized.onnx",
        weight_type=QuantType.QUInt8
    )

    print("Export successful! Saved quantized model as conv_tasnet_enhsingle_8k_quantized.onnx")

## Proposed Implementation

Interface `AudioClassSeparator` which contains a method `separateAudio` that:
- Takes as input audio data and an audio class
- Returns the separated audio class as audio data

Class `SpeechDenoiseSeparator` that implements `AudioClassSeparator`, using the Conv-TasNet model

Dependencies:
- `Category` Class which `separateAudio` takes as input
- Whichever form the team decides to encode audio data in (FloatArray, etc)

## Final Solution Proposals

**1. Run AudioSep on a Server Computer**

Whenever the app wants to separate audio, asks AudioSep running on a server computer to do the separation for it. Probably the weakest solution. Relies on an external powerful computer (how will we source this?). Also completely unscalable if OMI enters deployment, likely high delay, and high network data transfer.


**2. Utilise Multiple Target Extractors**

After classification, apply a unique target class extractor to isolate the audio source. For example, classifier detects dog -> run dog audio extractor. This keeps each separation computation as light as possible while preserving quality. However, there are also potential issues with this architecture. If we want to utilise the full scope of YAMNet's audio classes (521), it is likely unreasonable to package 500 extractor models into a local app. This approach becomes more unappealing the greater the class fidelity we want.

**3. Build Our Own Model**

If no such separation model that satisfy our purposes exist, we can simply build our own. For example, we can build a network using MobileNetV3 to generate a 2D time-frequency mask from a spectrogram, conditioned on YAMNet class vectors. This way, we can keep the separation model light while tailoring its capabilities to what we need for OMI specifically. There are also public audio separation training datasets that will help in model training. The largest downside to this approach is the development effort. This is a complicated task that the team has no prior experience in, and above all there is no guarantee we can make it work to a satisfactory degree. Compared to option 2, this solution bears the greater technical risk.
