# JSteg - Java based PNG Utilities & Steganography

A modular, self-contained Java-based PNG toolkit and steganography application built around a custom PNG decoder, encoder and custom steganography pipeline.

JSteg provides tools for decoding, rendering, and reconstructing PNG images, alongside multiple steganography techniques for embedding and extracting hidden data.

## Screenshots

### Main Interface

![JSteg Main Interface](screenshots/main-window.png)

### Image Rendering & Channel Visualization

![Image Rendering](screenshots/image-rendering.png)

### Examples

The following examples showcase the different steganography techniques supported by JSteg.

<table>
  <tr>
    <td align="center"><strong>LSB (Least Significant Bit)</strong></td>
    <td align="center"><strong>zTXt</strong></td>
    <td align="center"><strong>Channel Difference (Chan Diff)</strong></td>
  </tr>
  <tr>
    <td><img src="screenshots/lsb-example.png" width="250"></td>
    <td><img src="screenshots/ztxt-example.png" width="250"></td>
    <td><img src="screenshots/chan-diff-example.png" width="250"></td>
  </tr>
</table>

Try downloading these example images and loading them into JSteg to extract the hidden data and get a hands-on look at how each technique works.

## Features

### PNG Decoder
- Custom PNG decoder that parses PNG files into an internal image representation.
- Supports multiple PNG color types
- Implements PNG chunk parsing, processing, image decompression, scanline reconstruction, and all five PNG filtering algorithms.
- Handles palette data (`PLTE`), transparency (`tRNS`), and compressed text metadata (`zTXt`).

### PNG Encoder
- Custom PNG encoder that reconstructs valid PNG files from the internal image representation.
- Implements scanline serialization, PNG filtering, compression, and chunk generation.
- Automatically selects the optimal filter for each scanline based on the lowest sum of absolute residual values.
- Supports repeated decoding, modification, and encoding cycles.

### Image Viewer / Canvas
- Visualizes decoded PNG images.
- Allows individual image channels to be selected and inspected.
- Makes the underlying image structure directly observable.

### Steganography

JSteg implements three independent techniques for hiding and recovering data.

#### 1. zTXt Steganography
- Embeds payloads inside compressed PNG text metadata.
- Provides high-capacity data storage.

#### 2. LSB Steganography
- Embeds data using the least significant bits of pixel channels.
- Provides high-capacity pixel-based data embedding.

#### 3. Channel Difference Steganography
- Encodes data using the parity of differences between two image channels.
- Modifies channel values by at most ±1 when necessary.
- Supports images with at least two usable channels, including:
  - Grayscale + Alpha
  - RGB
  - RGBA
  - Palette-based images

## Architecture

The project follows a modular architecture in which the main components can operate independently.

```text
PNG Decoder ──→ Image Viewer / Canvas
      │
      ├──────→ Steganography
      │              │
      └──────────────→ PNG Encoder
```

The decoder, encoder, image viewer, and steganography functionality can be used independently without requiring the complete GUI application.

## Technologies

- **Language:** Java
- **GUI Framework:** Java Swing
- **Image Format:** PNG
- **Dependencies:** None (no external libraries required)

All PNG decoding, encoding, filtering, image representation, and steganography functionality is implemented within the project.

## Installation & Execution

### Requirements
- Java Development Kit (JDK)
- No external dependencies required.

### Compilation

From the project root directory:

```bash
javac -d out src/pngutil/*.java
```

### Execution

```bash
java -cp out pngutil.StegoUI
```


## GUI Usage

JSteg provides a graphical interface for encoding, decoding, and inspecting PNG images.

### 1. Load an Image
- Click **Browse...** to select a PNG file.
- The selected file's path will appear in the File / Directory field.
- Click **Decode** to parse the PNG and load it into the application's internal image representation.

### 2. Configure the Payload
- Enter the data you want to embed in the Data field.
- Select the data representation:
  - **Text:** Text payload.
  - **Hex:** Hexadecimal payload.
  - **Binary:** Binary payload.
- Select an encoding method from the Method dropdown:
  - **None:** Perform no steganography.
  - **zTXt:** Embed data in compressed PNG text metadata.
  - **LSB:** Embed data using pixel channel least significant bits.
  - **Channel Diff.:** Embed data using channel difference parity.

### 3. Encode
- Click **Encode** to apply the selected method to the decoded image.
- Operation messages and errors are displayed in the Log panel.
- The encoded image is kept in memory until saved.

### 4. Inspect the Image
- Click **Open Canvas** to open the Image Viewer.
- The canvas displays the encoded image and allows channel inspection and visualization.

#### Canvas Controls

| Key | Action |
|---|---|
| `C` | Cycle through image channels |
| `↑` | Decrease pixel height |
| `↓` | Increase pixel height |
| `←` | Decrease pixel width |
| `→` | Increase pixel width |
| `R` | Reset pixel dimensions and image position |
| Mouse Drag | Move the image around the canvas |

### 5. Save the Result
- Click **Save** to export the encoded image.
- Choose the destination and filename.
- The `.png` extension is automatically appended if omitted.

### 6. Search for Hidden Data
- Load an image using **Browse...** and **Decode**.
- Select the desired extraction method:
  - **zTXt**
  - **LSB**
  - **Channel Diff.**
  - **All:** Search using all supported extraction methods.
- Click **Search Image** to search for and extract hidden data.
- Results and operation messages are displayed in the Log panel.
- Press **Escape** while the Log panel is focused to clear its contents.

## Validation & Testing

The project underwent extensive testing to verify correctness and reliability.

Testing included:

- PNG encode/decode round-trip tests.
- Repeated decode → modify → encode cycles.
- Different PNG color types.
- Large payloads, including a 526,190-byte payload.
- Steganography recovery tests.
- Manual algorithm verification.
- PngSuite test images
- Final code review and cleanup.


## Notice

If you find this project useful, consider leaving a ⭐ on the repository. It helps others discover the project and shows your appreciation for the work.

Please note that this project may not be actively maintained.

## License

This project is licensed under the [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0).

See the [LICENSE](LICENSE) file for details.

## Third-Party Assets

This project includes third-party images used in demonstrations
and screenshots. These assets retain their respective copyrights
and licensing terms and are not covered by the project's
Apache License 2.0.

See [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)
for image sources, attribution, modifications, and licensing details.
