Secure Messenger Pro
====================

Run:
    python secure_messenger_pro.py

What is included:
- Encrypted messages with toy PKI / RSA-style keys
- Read-only messages
- Digital signatures
- Private mode
- Best-effort screenshot protection on Windows
- Hide chat when the window loses focus
- Seen status
- Self-destruct messages
- Export conversation
- Local JSON storage

Important:
- This is an educational project, not real secure cryptography.
- Screenshot blocking depends on the operating system.
- Data is saved in a file named secure_messenger_data.json next to the script.

Quick demo:
1. Run the app.
2. Create two users, for example alice and bob.
3. Login as alice and send a message to bob.
4. Mark some messages as read-only.
5. Try private mode and self-destruct messages.
6. Login as bob to read and verify signatures.
