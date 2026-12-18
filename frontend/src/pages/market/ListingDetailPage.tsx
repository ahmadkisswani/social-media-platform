import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiService } from '../../services/api';
import { useCurrentUser } from '../../hooks/useCurrentUser';
import Gallery from '../../components/market/Gallery';
import { formatPrice, listingFacts, whatsappLink } from '../../components/market/format';

export default function ListingDetailPage() {
  const id = Number(useParams().id);
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { data: me } = useCurrentUser();
  const [message, setMessage] = useState('Hi, is this still available?');

  const { data: listing, isLoading, error } = useQuery({
    queryKey: ['listing', id],
    queryFn: () => apiService.getListing(id),
  });

  const send = useMutation({
    mutationFn: () => apiService.messageSeller(id, message),
    onSuccess: (conversation) => navigate(`/inbox/${conversation.id}`),
  });

  const close = useMutation({
    mutationFn: () => apiService.closeListing(id),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['listing', id] }),
  });

  if (isLoading) return <p className="text-gray-500">Loading…</p>;
  if (error || !listing) return <p className="text-red-600">This listing could not be found.</p>;

  const mine = me?.id === listing.seller.id;
  const closed = listing.status === 'closed';

  return (
    <div className="max-w-5xl mx-auto grid gap-6 md:grid-cols-[3fr_2fr]">
      <div>
        <Gallery photos={listing.photos} alt={listing.title} />
        {listing.description && (
          <div className="card mt-4">
            <h2 className="font-semibold mb-2">Description</h2>
            <p className="whitespace-pre-line" dir="auto">{listing.description}</p>
          </div>
        )}
      </div>

      <aside className="space-y-4">
        <div className="card">
          {closed && (
            <p className="mb-2 inline-block rounded-full bg-gray-200 dark:bg-gray-700 px-3 py-0.5 text-sm">Closed</p>
          )}
          <h1 className="text-2xl font-bold" dir="auto">{listing.title}</h1>
          <p className="text-2xl font-bold text-blue-600 mt-1">{formatPrice(listing)}</p>
          <p className="text-gray-500 mt-1">{listingFacts(listing).join(' · ')}</p>
          <p className="text-sm mt-3">
            Seller: <Link className="text-blue-600" to={`/profile/${listing.seller.id}`}>{listing.seller.name}</Link>
          </p>
        </div>

        {mine ? (
          <div className="card space-y-2">
            <p className="text-sm text-gray-500">This is your listing.</p>
            {!closed && (
              <button className="btn-primary w-full" onClick={() => close.mutate()} disabled={close.isPending}>
                Mark as sold or rented
              </button>
            )}
          </div>
        ) : (
          !closed && (
            <div className="card space-y-3">
              <textarea
                className="input-field min-h-[80px]"
                value={message}
                maxLength={1000}
                onChange={(e) => setMessage(e.target.value)}
                aria-label="Message to the seller"
              />
              <button
                className="btn-primary w-full"
                onClick={() => send.mutate()}
                disabled={send.isPending || !message.trim()}
              >
                Message seller
              </button>
              {listing.phone && (
                <div className="grid grid-cols-2 gap-2">
                  <a href={`tel:${listing.phone}`} className="text-center rounded-lg border border-gray-300 dark:border-gray-600 py-2 font-semibold">
                    Call
                  </a>
                  {listing.whatsapp && (
                    <a
                      href={whatsappLink(listing.phone, `Hi, about "${listing.title}" on the market`)}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="text-center rounded-lg bg-green-600 hover:bg-green-700 text-white py-2 font-semibold"
                    >
                      WhatsApp
                    </a>
                  )}
                </div>
              )}
              {send.isError && <p className="text-sm text-red-600">Could not send. Try again.</p>}
            </div>
          )
        )}

        <div className="rounded-xl border border-amber-300 bg-amber-50 dark:bg-amber-950 dark:border-amber-800 p-3 text-sm">
          Stay safe: meet in a public place, see the car or part before paying, and never send money in advance.
        </div>
      </aside>
    </div>
  );
}
