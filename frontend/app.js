const codeInput = document.getElementById("codeInput");
const errorInput = document.getElementById("errorInput");
const startBtn = document.getElementById("startBtn");
const chatBox = document.getElementById("chatBox");
const replyArea = document.getElementById("replyArea");
const replyInput = document.getElementById("replyInput");
const sendReplyBtn = document.getElementById("sendReplyBtn");
const languageSelect = document.getElementById("languageSelect");

let currentSessionId = null;

function addMessage(sender, text, isTutor) {
  const div = document.createElement("div");
  div.className = "msg " + (isTutor ? "tutor-msg" : "student-msg");
  div.innerHTML = "<strong>" + sender + ":</strong> " + text;
  chatBox.appendChild(div);
  chatBox.scrollTop = chatBox.scrollHeight;
  return div;
}

startBtn.addEventListener("click", async () => {
  const code = codeInput.value.trim();
  const error = errorInput.value.trim();

  if (!code) {
    alert("Please paste some code first!");
    return;
  }

  chatBox.innerHTML = "";
  addMessage("Tutor", "Looking at your code and preparing a small hint...", true);

  try {
    const res = await fetch("/api/start", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
  code,
  error,
  language: languageSelect.value
})
    });
    const data = await res.json();
    currentSessionId = data.sessionId;
    chatBox.innerHTML = "";
    addMessage("Tutor", data.question, true);
    replyArea.style.display = "block";
  } catch (err) {
    chatBox.innerHTML = "";
    addMessage("Tutor", "Could not reach the Java backend yet. Let's start the server next!", true);
  }
});

sendReplyBtn.addEventListener("click", async () => {
  const reply = replyInput.value.trim();
  if (!reply || !currentSessionId) return;

  addMessage("You", reply, false);
  replyInput.value = "";
  const thinkingMsg = addMessage("Tutor", "Thinking...", true);

  try {
    const res = await fetch("/api/reply", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
  sessionId: currentSessionId,
  reply,
  code: codeInput.value.trim(),
  error: errorInput.value.trim(),
  language: languageSelect.value
})
    });
    const data = await res.json();
    thinkingMsg.remove();
    addMessage("Tutor", data.question, true);
  } catch (err) {
    thinkingMsg.remove();
    addMessage("Tutor", "Something went wrong while sending your answer.", true);
  }
});