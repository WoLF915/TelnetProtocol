# COS332 Practical Assignment 2 — Telnet Appointment Server

> **University of Pretoria | Computer Networks (COS332)**

---

## 📋 Overview

A multi-user appointment management system implemented as a custom **Telnet server** written in Java. After the server starts, all interaction happens exclusively through a standard Telnet client — there is no further interaction via the server console during operation.

The server manages a database of appointments stored in a plain text file and provides functionality to add, list, search and delete appointments. It uses **ANSI escape sequences** for a visually structured terminal interface and supports multiple simultaneous users through Java threading.

---

## 🧠 Concepts Learned

### The Telnet Protocol (RFC 854)
Telnet is one of the oldest networking protocols, providing a bidirectional text communication channel over TCP. A Telnet client connects to a server on a specified port and sends each character typed by the user directly to the server over the TCP connection.

Telnet simply passes raw bytes between client and server — the server reads these bytes, processes them, and writes bytes back. This makes Telnet useful for manually testing any text-based protocol.

### Character Echoing
Characters typed by the user are **not automatically displayed** on screen in Telnet. The server must echo each received character back to the client. This is why the program reads input one character at a time and immediately writes each character back to the client's output stream.

### Telnet Negotiation
Telnet supports option negotiation using special command sequences starting with byte `255` (IAC — Interpret As Command). This server sends negotiation bytes when a client connects to establish correct echo behaviour:

```
255 251 1  → WILL ECHO
255 251 3  → WILL SUPPRESS-GO-AHEAD
255 253 3  → DO SUPPRESS-GO-AHEAD
```

### Socket Programming
The server uses Java's `ServerSocket` to listen on port 55555. When a client connects, `accept()` returns a `Socket` object. The server reads from the socket's `InputStream` and writes to its `OutputStream` — raw socket programming with no abstractions.

### ANSI Escape Sequences
Special byte sequences that control terminal behaviour:

| Sequence | Effect |
|----------|--------|
| `ESC[2J` | Clear the entire screen |
| `ESC[row;colH` | Move cursor to position |
| `ESC[32m` | Green text |
| `ESC[33m` | Yellow text |
| `ESC[36m` | Cyan text |
| `ESC[0m` | Reset all formatting |

### Multi-Threading
Each client connection is handled in its own Java thread, allowing multiple users to connect simultaneously without blocking each other. File operations are marked `synchronized` to prevent data corruption from concurrent access.

### Character-by-Character Input
The server reads one character at a time to support features like backspace handling. When ASCII 8 or 127 (backspace) is received, the server removes the last character from the buffer and sends `\b \b` to erase it visually on the client screen.

### File-Based Storage
Appointments are stored in `appointments.txt` with pipe-separated fields:
```
date|time|person|description
```

---

## ⚙️ How It Works

```
Server starts → binds to port 55555
        ↓
Client connects via Telnet
        ↓
New thread spawned for this client
        ↓
Server sends Telnet negotiation bytes
        ↓
Welcome screen displayed using ANSI sequences
        ↓
Menu loop — reads one character at a time
        ↓
Branches to add / list / search / delete
        ↓
All data saved to appointments.txt
```

---

## 🗂️ Files in This Repository

| File | Description |
|------|-------------|
| `AppointmentServer.java` | Complete Java source code |
| `AppointmentServer.class` | Compiled bytecode |
| `assignment2.zip` | Submission archive |

---

## 🚀 How to Run

### Compile
```bash
javac AppointmentServer.java
```

### Start the Server
```bash
java AppointmentServer
```
The terminal will sit idle — this is correct. The server is waiting for connections.

### Connect via Telnet
Open a **second terminal** and run:
```bash
sudo apt install telnet   # if not installed
telnet localhost 55555
```

---

## 📖 Usage Guide

| Option | Action |
|--------|--------|
| `1` | Add a new appointment |
| `2` | List all appointments |
| `3` | Search by keyword |
| `4` | Delete an appointment |
| `5` | Exit and close connection |

---

## ✅ Compliance Notes

- All interaction occurs through Telnet — no console output during demonstration
- Server echoes all input back to the client manually
- Multiple simultaneous users supported via threading
- No Telnet libraries used — raw socket streams only
- Data file operations synchronized for thread safety
