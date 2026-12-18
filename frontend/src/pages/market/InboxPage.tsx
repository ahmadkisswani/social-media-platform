import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { apiService } from '../../services/api';

export default function InboxPage() {
  const { data: conversations, isLoading } = useQuery({
    queryKey: ['conversations'],
    queryFn: () => apiService.getConversations(),
    refetchInterval: 15_000,
  });

  return (
    <div className="max-w-2xl mx-auto">
      <h1 className="text-2xl font-bold mb-4">Inbox</h1>
      {isLoading && <p className="text-gray-500">Loading…</p>}
      {conversations?.length === 0 && (
        <div className="card text-center py-8">
          <p className="font-semibold">No messages yet</p>
          <p className="text-gray-500">When you message a seller, or a buyer messages you, it shows up here.</p>
        </div>
      )}
      <ul className="space-y-2">
        {conversations?.map((c) => (
          <li key={c.id}>
            <Link to={`/inbox/${c.id}`} className="card flex items-center gap-3 hover:shadow-lg transition-shadow">
              <div className="flex-1 min-w-0">
                <p className="flex items-center gap-2">
                  <span className={c.unread ? 'font-bold' : 'font-semibold'}>{c.with.name}</span>
                  <span className="text-xs text-gray-500">{c.myRole === 'buyer' ? 'Seller' : 'Buyer'}</span>
                </p>
                <p className="text-sm text-gray-500 truncate" dir="auto">{c.listingTitle}</p>
                <p className={`text-sm truncate ${c.unread ? 'font-semibold' : 'text-gray-600 dark:text-gray-400'}`} dir="auto">
                  {c.lastMessage.fromMe ? 'You: ' : ''}{c.lastMessage.body}
                </p>
              </div>
              {c.unread && <span className="w-2.5 h-2.5 rounded-full bg-blue-600" aria-label="Unread" />}
            </Link>
          </li>
        ))}
      </ul>
    </div>
  );
}
