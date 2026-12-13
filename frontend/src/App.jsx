import { useEffect, useId, useState } from "react";
import ReactMarkdown from "react-markdown";
import remarkGfm from "remark-gfm";
import DOMPurify from "dompurify";

const defaultDevices = [
  "Oscilloscope",
  "Function Generator",
  "Megger",
  "Spectrum Analyzer",
  "Digital Multimeter",
  "PLC",
  "Bench Power Supply",
];

async function* readSse(response) {
  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buffer = "";

  function parseFrame(frame) {
    let event = "message";
    const data = [];

    for (const line of frame.split(/\r?\n/)) {
      if (line.startsWith("event:")) event = line.slice(6).trim();
      if (line.startsWith("data:")) data.push(line.slice(5).trimStart());
    }

    return data.length ? { event, data: data.join("\n") } : null;
  }

  try {
    while (true) {
      const { value, done } = await reader.read();
      buffer += decoder.decode(value || new Uint8Array(), { stream: !done });
      const frames = buffer.split(/\r\n\r\n|\n\n|\r\r/);
      buffer = frames.pop() || "";

      for (const frame of frames) {
        const parsed = parseFrame(frame);
        if (parsed) yield parsed;
      }

      if (done) {
        const parsed = parseFrame(buffer);
        if (parsed) yield parsed;
        break;
      }
    }
  } finally {
    reader.releaseLock();
  }
}

function MermaidDiagram({ source }) {
  const reactId = useId().replace(/[^a-zA-Z0-9_-]/g, "");
  const [svg, setSvg] = useState("");
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    let cancelled = false;
    import("mermaid")
      .then(({ default: mermaid }) => {
        mermaid.initialize({ startOnLoad: false, securityLevel: "strict" });
        return mermaid.render(`diagram-${reactId}`, source);
      })
      .then(({ svg: renderedSvg }) => {
        if (!cancelled) {
          setSvg(DOMPurify.sanitize(renderedSvg, { USE_PROFILES: { svg: true } }));
          setFailed(false);
        }
      })
      .catch(() => {
        if (!cancelled) setFailed(true);
      });

    return () => {
      cancelled = true;
    };
  }, [reactId, source]);

  if (failed) {
    return <pre className="overflow-x-auto rounded bg-slate-950 p-3 text-sm">{source}</pre>;
  }

  return svg
    ? <div className="my-4 overflow-x-auto rounded-lg bg-white p-3" dangerouslySetInnerHTML={{ __html: svg }} />
    : <p className="text-sm text-slate-400">Rendering diagram…</p>;
}

function Markdown({ content }) {
  return (
    <div className="markdown max-w-none break-words">
      <ReactMarkdown
        remarkPlugins={[remarkGfm]}
        components={{
          table: ({ children }) => (
            <div className="my-3 overflow-x-auto">
              <table>{children}</table>
            </div>
          ),
          code: ({ className, children, ...props }) => {
            const language = /language-(\w+)/.exec(className || "")?.[1];
            if (language === "mermaid") {
              return <MermaidDiagram source={String(children).replace(/\n$/, "")} />;
            }
            return (
              <code className={className} {...props}>
                {children}
              </code>
            );
          },
        }}
      >
        {content}
      </ReactMarkdown>
    </div>
  );
}

export default function App() {
  const [devices, setDevices] = useState(defaultDevices);
  const [selectedDevice, setSelectedDevice] = useState(defaultDevices[0]);
  const [question, setQuestion] = useState("");
  const [messages, setMessages] = useState([]);
  const [busy, setBusy] = useState(false);
  const [catalogUnavailable, setCatalogUnavailable] = useState(false);
  const [historyUnavailable, setHistoryUnavailable] = useState(false);
  const [historyLoading, setHistoryLoading] = useState(true);
  const [conversationId] = useState(() => {
    const storedId = sessionStorage.getItem("instrument-guide-conversation-id");
    if (storedId) return storedId;
    const newId = crypto.randomUUID();
    sessionStorage.setItem("instrument-guide-conversation-id", newId);
    return newId;
  });

  useEffect(() => {
    let cancelled = false;
    fetch("/api/v1/devices")
      .then((response) => {
        if (!response.ok) throw new Error(`Catalog request failed (${response.status})`);
        return response.json();
      })
      .then((records) => {
        if (!cancelled && Array.isArray(records) && records.length > 0) {
          setDevices(records.map((record) => record.name));
          setCatalogUnavailable(false);
        }
      })
      .catch(() => {
        if (!cancelled) setCatalogUnavailable(true);
      });

    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    let cancelled = false;
    fetch(`/api/v1/history/${encodeURIComponent(conversationId)}`)
      .then((response) => {
        if (!response.ok) throw new Error(`History request failed (${response.status})`);
        return response.json();
      })
      .then((turns) => {
        if (!cancelled) {
          setMessages(turns.map((turn, index) => ({
            id: `saved-${index}`,
            role: turn.role,
            content: turn.content,
            sources: turn.citations || [],
          })));
          setHistoryUnavailable(false);
        }
      })
      .catch(() => {
        if (!cancelled) setHistoryUnavailable(true);
      })
      .finally(() => {
        if (!cancelled) setHistoryLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [conversationId]);

  async function submit(event) {
    event.preventDefault();
    const text = question.trim();
    if (!text || busy || historyLoading) return;

    const userId = crypto.randomUUID();
    const answerId = crypto.randomUUID();
    setQuestion("");
    setBusy(true);
    setMessages((current) => [
      ...current,
      { id: userId, role: "user", content: text },
      { id: answerId, role: "assistant", content: "", sources: [] },
    ]);

    try {
      const response = await fetch("/api/v1/ai/answers", {
        method: "POST",
        headers: { "Content-Type": "application/json", Accept: "text/event-stream" },
        body: JSON.stringify({
          conversationId,
          device: selectedDevice,
          question: text,
        }),
      });

      if (!response.ok || !response.body) {
        throw new Error(`Request failed (${response.status})`);
      }

      for await (const item of readSse(response)) {
        if (item.event === "delta") {
          setMessages((current) =>
            current.map((message) =>
              message.id === answerId
                ? { ...message, content: message.content + item.data }
                : message,
            ),
          );
        } else if (item.event === "sources") {
          const sources = JSON.parse(item.data);
          setMessages((current) =>
            current.map((message) =>
              message.id === answerId ? { ...message, sources } : message,
            ),
          );
        } else if (item.event === "error") {
          throw new Error(item.data);
        }
      }
    } catch (error) {
      setMessages((current) =>
        current.map((message) =>
          message.id === answerId
            ? {
                ...message,
                content: message.content
                  ? `${message.content}\n\n_Stream interrupted: ${error.message}_`
                  : `Unable to complete the answer: ${error.message}`,
              }
            : message,
        ),
      );
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="min-h-screen bg-slate-950 text-slate-100 md:flex">
      <aside className="w-full border-b border-slate-800 p-4 md:min-h-screen md:w-72 md:border-b-0 md:border-r">
        <h1 className="text-xl font-semibold">Instrument Guide</h1>
        <p className="mt-1 text-sm text-slate-400">Choose a device to add context.</p>
        {catalogUnavailable && (
          <p className="mt-2 text-xs text-amber-300">
            Catalog is offline; showing built-in device choices.
          </p>
        )}
        {historyUnavailable && (
          <p className="mt-2 text-xs text-amber-300">
            Saved history is unavailable; new turns may not be stored.
          </p>
        )}
        <nav className="mt-5 grid grid-cols-2 gap-2 md:grid-cols-1" aria-label="Device explorer">
          {devices.map((device) => (
            <button
              key={device}
              type="button"
              onClick={() => setSelectedDevice(device)}
              aria-pressed={device === selectedDevice}
              className={`rounded-lg px-3 py-2 text-left text-sm ${
                device === selectedDevice
                  ? "bg-cyan-400 text-slate-950"
                  : "bg-slate-900 hover:bg-slate-800"
              }`}
            >
              {device}
            </button>
          ))}
        </nav>
        <p className="mt-5 text-xs text-slate-500">
          Include the exact make and model for device-specific ratings and connections.
        </p>
      </aside>

      <section className="flex min-h-screen min-w-0 flex-1 flex-col">
        <header className="border-b border-slate-800 px-5 py-4">
          <h2 className="font-medium">{selectedDevice} assistant</h2>
          <p className="text-sm text-slate-400">Engineering guidance with datasheet references</p>
        </header>

        <div className="flex-1 space-y-5 overflow-y-auto p-4 md:p-8">
          {messages.length === 0 && (
            <div className="mx-auto mt-12 max-w-xl rounded-xl border border-slate-800 bg-slate-900 p-6">
              <h3 className="text-lg font-semibold">Ask about an instrument or device</h3>
              <p className="mt-2 text-sm text-slate-400">
                Ask about measurement setup, specifications, calibration, or troubleshooting.
                Verify safety-critical details against the exact manual.
              </p>
            </div>
          )}

          {messages.map((message) => (
            <article
              key={message.id}
              className={`mx-auto max-w-4xl rounded-xl p-4 ${
                message.role === "user" ? "bg-slate-900" : "bg-slate-900/60"
              }`}
            >
              <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-cyan-300">
                {message.role === "user" ? "You" : "Technical assistant"}
              </p>
              {message.role === "user" ? (
                <p className="whitespace-pre-wrap">{message.content}</p>
              ) : (
                <>
                  <Markdown content={message.content || (busy ? "Thinking…" : "")} />
                  {message.sources?.length > 0 && (
                    <details className="mt-4 text-sm text-slate-300">
                      <summary className="cursor-pointer">Retrieved sources</summary>
                      <ul className="mt-2 list-inside list-disc">
                        {message.sources.map((source) => (
                          <li key={source.id}>
                            [{source.id}] {source.title}, page {source.page}
                          </li>
                        ))}
                      </ul>
                    </details>
                  )}
                </>
              )}
            </article>
          ))}
        </div>

        <form onSubmit={submit} className="border-t border-slate-800 p-4 md:px-8">
          <div className="mx-auto flex max-w-4xl gap-3">
            <label className="sr-only" htmlFor="question">Your engineering question</label>
            <textarea
              id="question"
              value={question}
              onChange={(event) => setQuestion(event.target.value)}
              onKeyDown={(event) => {
                if (event.key === "Enter" && !event.shiftKey) {
                  event.preventDefault();
                  event.currentTarget.form.requestSubmit();
                }
              }}
              rows={2}
              maxLength={8000}
              placeholder={`Ask about a ${selectedDevice.toLowerCase()}...`}
              className="min-w-0 flex-1 resize-y rounded-lg border border-slate-700 bg-slate-900 p-3 outline-none focus:border-cyan-400"
            />
            <button
              type="submit"
              disabled={busy || historyLoading || !question.trim()}
              className="self-end rounded-lg bg-cyan-400 px-5 py-3 font-semibold text-slate-950 disabled:cursor-not-allowed disabled:opacity-50"
            >
              {busy ? "Answering…" : "Send"}
            </button>
          </div>
          <p className="mx-auto mt-2 max-w-4xl text-xs text-slate-500">
            Do not rely on AI output as the sole authority for hazardous work.
          </p>
        </form>
      </section>
    </main>
  );
}
