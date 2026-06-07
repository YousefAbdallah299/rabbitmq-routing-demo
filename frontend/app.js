const form = document.querySelector("#messageForm");
const senderInput = document.querySelector("#senderInput");
const contentInput = document.querySelector("#contentInput");
const routeInput = document.querySelector("#routeInput");
const sendButton = document.querySelector("#sendButton");
const statusLine = document.querySelector("#statusLine");

const consumers = [
  {
    name: "primary",
    streamUrl: "/api/consumer/messages/stream",
    messages: [],
    connectionState: document.querySelector("#primaryConnectionState"),
    messageCount: document.querySelector("#primaryMessageCount"),
    messageList: document.querySelector("#primaryMessageList"),
    emptyState: document.querySelector("#primaryEmptyState"),
    eventSource: null,
  },
  {
    name: "broadcast",
    streamUrl: "/api/broadcast-consumer/messages/stream",
    messages: [],
    connectionState: document.querySelector("#broadcastConnectionState"),
    messageCount: document.querySelector("#broadcastMessageCount"),
    messageList: document.querySelector("#broadcastMessageList"),
    emptyState: document.querySelector("#broadcastEmptyState"),
    eventSource: null,
  },
];

form.addEventListener("submit", async (event) => {
  event.preventDefault();
  await sendMessage();
});

async function sendMessage() {
  setBusy(true);
  setStatus("Publishing...", false);

  try {
    const response = await fetch("/api/producer/messages", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        sender: senderInput.value,
        content: contentInput.value,
        route: routeInput.value,
      }),
    });

    if (!response.ok) {
      throw new Error(await readError(response));
    }

    const result = await response.json();
    setStatus(`Message ${result.id} published through ${result.route.toLowerCase()}`, false);
    contentInput.value = "";
  } catch (error) {
    setStatus(error.message || "Could not publish message", true);
  } finally {
    setBusy(false);
  }
}

function setBusy(isBusy) {
  sendButton.disabled = isBusy;
  sendButton.querySelector("span").textContent = isBusy ? "Sending" : "Send";
}

function setStatus(message, isError) {
  statusLine.textContent = message;
  statusLine.classList.toggle("error", isError);
}

async function readError(response) {
  const text = await response.text();

  if (!text) {
    return `${response.status} ${response.statusText}`;
  }

  try {
    const parsed = JSON.parse(text);
    return parsed.detail || parsed.message || text;
  } catch {
    return text;
  }
}

function connectConsumers() {
  for (const consumer of consumers) {
    connectConsumer(consumer);
  }
}

function connectConsumer(consumer) {
  if (consumer.eventSource) {
    consumer.eventSource.close();
  }

  consumer.connectionState.textContent = "Connecting";
  consumer.eventSource = new EventSource(consumer.streamUrl);

  consumer.eventSource.addEventListener("open", () => {
    consumer.connectionState.textContent = "Ready";
  });

  consumer.eventSource.addEventListener("message", (event) => {
    consumer.messages.unshift(JSON.parse(event.data));
    renderConsumerMessages(consumer);
    consumer.connectionState.textContent = "Ready";
  });

  consumer.eventSource.addEventListener("error", () => {
    consumer.connectionState.textContent = "Offline";
  });
}

function renderConsumerMessages(consumer) {
  consumer.messageList.innerHTML = "";
  consumer.messageCount.textContent = String(consumer.messages.length);
  consumer.emptyState.hidden = consumer.messages.length > 0;

  for (const message of consumer.messages) {
    const item = document.createElement("li");
    item.className = "message-item";

    const meta = document.createElement("div");
    meta.className = "message-meta";
    meta.textContent = [
      message.route?.toLowerCase() || "unknown",
      message.sender || "unknown sender",
      `published ${formatDate(message.publishedAt)}`,
      `received ${formatDate(message.receivedAt)}`,
    ].join(" | ");

    const content = document.createElement("p");
    content.className = "message-content";
    content.textContent = message.content;

    item.append(meta, content);
    consumer.messageList.append(item);
  }
}

function formatDate(value) {
  if (!value) {
    return "unknown";
  }

  return new Intl.DateTimeFormat(undefined, {
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
  }).format(new Date(value));
}

connectConsumers();
