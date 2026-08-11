# FaceNet Model Setup Instructions

## Required File
- **Filename:** `facenet.tflite`
- **Location:** Place in `app/src/main/assets/` directory

## Download Options

### Option 1: Pre-trained FaceNet Model
Download the MobileFaceNet or FaceNet TensorFlow Lite model:

1. **MobileFaceNet (Recommended - Smaller, faster)**
   - Download from: https://github.com/sirius-ai/MobileFaceNet_TF
   - Convert to TFLite format
   - Rename to `facenet.tflite`

2. **FaceNet Inception ResNet**
   - Download from: https://github.com/nyoki-mtl/keras-facenet
   - Use the `facenet_keras.h5` model
   - Convert to TFLite using the script below

### Option 2: Download Pre-converted TFLite Model
- Search for "facenet.tflite" on GitHub or TensorFlow Hub
- Common sources:
  - https://tfhub.dev/google/collections/facenet/1
  - https://github.com/sirius-ai/MobileFaceNet_TF

## Conversion Script (if needed)
If you have a Keras/TF model, convert it to TFLite:

```python
import tensorflow as tf

# Load your FaceNet model
model = tf.keras.models.load_model('facenet_keras.h5')

# Convert to TFLite
converter = tf.lite.TFLiteConverter.from_keras_model(model)
converter.optimizations = [tf.lite.Optimize.DEFAULT]
tflite_model = converter.convert()

# Save the model
with open('facenet.tflite', 'wb') as f:
    f.write(tflite_model)
```

## Model Specifications
- **Input:** 160x160x3 RGB image
- **Output:** 512-dimensional embedding vector
- **Input normalization:** Mean=127.5, Std=128.0
- **Expected size:** ~20-90 MB (depending on architecture)

## Verification
After placing the model file:
1. Build the project
2. Check logcat for "FaceNet model loaded successfully"
3. If you see errors, verify the model file is correctly named and placed

## Alternative: Test Without Model
For initial testing without a model, you can:
1. Comment out the FaceNet model initialization
2. Use mock embeddings (random vectors)
3. Focus on UI and Firebase integration first
4. Add the real model later for face recognition

## Important Notes
- The model file should be placed at: `app/src/main/assets/facenet.tflite`
- Do NOT commit the model file to git (add to .gitignore if large)
- Model size can be 20-90 MB depending on the architecture
- For production, consider using model optimization techniques
