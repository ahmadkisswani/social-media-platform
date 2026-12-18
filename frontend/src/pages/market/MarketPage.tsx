import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useInfiniteQuery } from '@tanstack/react-query';
import { apiService } from '../../services/api';
import { ListingFilters, PART_TYPES, PartType } from '../../types';
import ListingCard from '../../components/market/ListingCard';
import { capitalize } from '../../components/market/format';

type Tab = 'all' | 'sale' | 'rent' | 'parts';

const TABS: { id: Tab; label: string }[] = [
  { id: 'all', label: 'All' },
  { id: 'sale', label: 'Cars for sale' },
  { id: 'rent', label: 'Cars for rent' },
  { id: 'parts', label: 'Parts' },
];

function filtersFor(tab: Tab, make: string, partType: PartType | '', q: string): ListingFilters {
  const base: ListingFilters = { make: make.trim() || undefined, q: q.trim() || undefined };
  if (tab === 'sale') return { ...base, category: 'car', kind: 'sale' };
  if (tab === 'rent') return { ...base, category: 'car', kind: 'rent' };
  if (tab === 'parts') return { ...base, category: 'part', partType: partType || undefined };
  return base;
}

export default function MarketPage() {
  const [tab, setTab] = useState<Tab>('all');
  const [make, setMake] = useState('');
  const [q, setQ] = useState('');
  const [partType, setPartType] = useState<PartType | ''>('');
  const filters = filtersFor(tab, make, partType, q);

  const { data, fetchNextPage, hasNextPage, isFetchingNextPage, isLoading, error } = useInfiniteQuery({
    queryKey: ['market', filters],
    queryFn: ({ pageParam }) => apiService.browseListings(filters, pageParam),
    getNextPageParam: (last) => last.nextCursor ?? undefined,
    initialPageParam: undefined as string | undefined,
  });
  const listings = data?.pages.flatMap((page) => page.items) ?? [];

  return (
    <div className="max-w-6xl mx-auto">
      <div className="flex items-center justify-between mb-4 gap-4">
        <h1 className="text-2xl font-bold">Market</h1>
        <Link to="/market/new" className="btn-primary">Sell or rent</Link>
      </div>

      <div className="flex gap-2 overflow-x-auto pb-2 mb-3" role="tablist">
        {TABS.map((t) => (
          <button
            key={t.id}
            role="tab"
            aria-selected={tab === t.id}
            onClick={() => setTab(t.id)}
            className={`whitespace-nowrap rounded-full px-4 py-1.5 text-sm font-semibold border ${
              tab === t.id
                ? 'bg-blue-600 border-blue-600 text-white'
                : 'bg-white dark:bg-gray-800 border-gray-300 dark:border-gray-600'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-2 mb-6">
        <input className="input-field" placeholder="Search" value={q} onChange={(e) => setQ(e.target.value)} />
        <input
          className="input-field"
          placeholder={tab === 'parts' ? 'Fits make, e.g. BMW' : 'Make, e.g. Toyota'}
          value={make}
          onChange={(e) => setMake(e.target.value)}
        />
        {tab === 'parts' && (
          <select className="input-field" value={partType} onChange={(e) => setPartType(e.target.value as PartType | '')}>
            <option value="">All parts</option>
            {PART_TYPES.map((type) => (
              <option key={type} value={type}>{capitalize(type)}</option>
            ))}
          </select>
        )}
      </div>

      {isLoading && <p className="text-gray-500">Loading…</p>}
      {error && <p className="text-red-600">Could not load the market. Try again.</p>}
      {!isLoading && listings.length === 0 && (
        <div className="card text-center py-10">
          <p className="font-semibold mb-1">Nothing here yet</p>
          <p className="text-gray-500 mb-4">Be the first to list a car or a part.</p>
          <Link to="/market/new" className="btn-primary">Sell or rent</Link>
        </div>
      )}

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
        {listings.map((listing) => (
          <ListingCard key={listing.id} listing={listing} />
        ))}
      </div>

      {hasNextPage && (
        <div className="text-center mt-6">
          <button className="btn-primary" onClick={() => fetchNextPage()} disabled={isFetchingNextPage}>
            {isFetchingNextPage ? 'Loading…' : 'Show more'}
          </button>
        </div>
      )}
    </div>
  );
}
