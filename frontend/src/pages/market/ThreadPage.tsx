import { useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { apiService } from '../../services/api';
import { ChatMessage } from '../../types';

/** One conversation. New messages are fetched every few seconds with ?after=<last id>. */
export default function ThreadPage() {
  const id = Number(useParams().id);
  const queryClient = useQueryClient();
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [text, setText] = useState('');
  const [sending, setSending] = useState(false);
  const bottom = useRef<HTMLDivElement>(null);
  const lastId = messages.length ? messages[messages.length - 1].id : undefined;

  const { data: thread, isError } = useQuery({
    queryKey: ['thread', id, lastId],
    queryFn: () => apiService.getThread(id, lastId),
    refetchInterval: 5000,
  });

  useEffect(() => {
    if (thread?.messages.length) {
      setMessages((current) => {
        const known = new Set(current.map((m) => m.id));
        return [...current, ...thread.messages.filter((m) => !known.has(m.id))];
      });
      queryClient.invalidateQueries({ queryKey: ['conversations'] });
    }
  }, [thread, queryClient]);

  useEffect(() => {
    bottom.current?.scrollIntoView({ block: 'end' });
  }, [messages.length]);

  const send = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!text.trim()) return;
    setSending(true);
    try {
      const message = await apiService.reply(id, text);
      setMessages((current) => [...current, message]);
      setText('');
    } finally {
      setSending(false);
    }
  };

  if (isError) return <p className="text-red-600">This conversation could not be found.</p>;
  const conversation = thread?.conversation;

  return (
    <div className="max-w-2xl mx-auto card flex flex-col h-[calc(100vh-10rem)]">
      {conversation && (
        <header className="border-b border-gray-200 dark:border-gray-700 pb-3 mb-3">
          <p className="font-semibold">{conversation.with.name}</p>
          <Link to={`/market/${conversation.listingId}`} className="text-sm text-blue-600" dir="auto">
            {conversation.listingTitle}
          </Link>
        </header>
      )}
      <div className="flex-1 overflow-y-auto space-y-2">
        <p className="text-xs text-center text-gray-500 mb-2">
          Meet in a public place and never pay before you see the car or part.
        </p>
        {messages.map((m) => (
          <div key={m.id} className={`flex ${m.fromMe ? 'justify-end' : 'justify-start'}`}>
            <p
              dir="auto"
              className={`max-w-[80%] rounded-2xl px-3 py-2 whitespace-pre-line ${
                m.fromMe ? 'bg-blue-600 text-white' : 'bg-gray-100 dark:bg-gray-700'
              }`}
            >
              {m.body}
            </p>
          </div>
        ))}
        <div ref={bottom} />
      </div>
      <form onSubmit={send} className="flex gap-2 pt-3">
        <input
          className="input-field"
          placeholder="Write a message"
          value={text}
          maxLength={1000}
          onChange={(e) => setText(e.target.value)}
          aria-label="Message"
        />
        <button className="btn-primary" disabled={sending || !text.trim()}>Send</button>
      </form>
    </div>
  );
}
