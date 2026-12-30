# MincraftServerAI

**MincraftServerAI** is a lightweight, server-side NeoForge mod for **Minecraft 1.21.1** that runs a local large language model (LLM) natively inside the server process via `java-llama.cpp`.

It allows players to chat naturally about everyday topics, general knowledge, and small talk directly in the in-game chat—without relying on external cloud APIs, internet access, or third-party servers.

---

## Features

* **100% Local & Offline Inference:** Powered by [java-llama.cpp](https://github.com), executing GGUF models directly on the server CPU.
* **Server-Side Only:** Players do not need to install the mod on their client to use it.
* **Lag-Free Asynchronous Processing:** All inference runs off the main server tick thread (`CompletableFuture`) so gameplay stays smooth.
* **Safe & Read-Only:** The AI only reads chat prompts and posts text responses—it has zero access to world modification, server commands, or file writes.
* **Llama 3.2 Ready:** Pre-configured for Meta's `Llama-3.2-Instruct` GGUF models.

---

## Requirements

* **Minecraft:** `1.21.1`
* **Mod Loader:** `NeoForge 21.1+`
* **Java:** `Java 21`
* **Server RAM:** At least **2.5 – 3 GB of free RAM** allocated in addition to your existing world and mods (when using a 3B Q4 model).

---

## Installation

1. Download the latest `mincraftserverai-1.0.0.jar` from the **Releases** or **Actions** artifacts tab.
2. Place the `.jar` file into your server's `/mods` directory.
3. Download a Llama 3.2 GGUF model (recommended for efficiency: `Llama-3.2-3B-Instruct-Q4_K_S.gguf` from [Hugging Face](https://huggingface.co)).
4. Rename the downloaded model file to **`model.gguf`** and upload it to:
   ```text
   /config/mincraftserverai/model.gguf
   ```
5. Start your server. Once loaded, the console will log:
   ```text
   [MincraftServerAI] Language model loaded successfully.
   ```

---

## Usage

Type the following command in the in-game chat (or server console):

```text
/ai <your message>
```

**Example:**
```text
/ai Hey! What should I cook for dinner tonight?
```

---

## Building from Source

This repository includes a GitHub Actions workflow that automatically builds the mod on every push. To build manually:

```bash
./gradlew build
```

The compiled mod `.jar` will be generated in `build/libs/`.

---

## License

This project is licensed under the **MIT License**.
