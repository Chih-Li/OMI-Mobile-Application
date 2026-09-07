import base64
import json
from io import BytesIO

import torch
from fastapi import FastAPI, WebSocket, WebSocketDisconnect

from AudioSep.pipeline import build_audiosep, separate_audio

app = FastAPI()


@app.websocket("/audio_transfer")
async def audio_transfer(websocket: WebSocket):
    await websocket.accept()
    print("Client connected!")

    try:
        while True:
            data = json.loads(await websocket.receive_text())
            categories: list[str] = data["categories"]
            pcm_audio: str = data["pcm_audio"]

            device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
            print(f"Using device: {device}")

            model = build_audiosep(
                config_yaml="AudioSep/config/audiosep_base.yaml",
                checkpoint_path="AudioSep/checkpoint/audiosep_base_4M_steps.ckpt",
                device=device,
            )
            output = {}
            for category in categories:
                audio_output = BytesIO()
                separate_audio(
                    model,
                    BytesIO(base64.b64decode(pcm_audio)),
                    category,
                    audio_output,
                    device,
                )
                output[category] = base64.b64encode(audio_output.getvalue()).decode(
                    "utf-8"
                )

            await websocket.send_text(json.dumps(output))

    except WebSocketDisconnect:
        print("Client disconnected gracefully.")
