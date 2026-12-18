import { Link } from 'react-router-dom';
import { Listing } from '../../types';
import { formatPrice, listingFacts } from './format';

export default function ListingCard({ listing }: { listing: Listing }) {
  const cover = listing.photos[0];
  return (
    <Link to={`/market/${listing.id}`} className="card p-0 overflow-hidden block hover:shadow-lg transition-shadow">
      <div className="relative aspect-[4/3] bg-gray-200 dark:bg-gray-700">
        {cover ? (
          <img src={cover.url} alt={listing.title} className="w-full h-full object-cover" loading="lazy" />
        ) : (
          <div className="w-full h-full flex items-center justify-center text-gray-500 text-sm">No photo</div>
        )}
        <span className="absolute top-2 left-2 rounded-full bg-white/90 px-2 py-0.5 text-xs font-semibold text-gray-900">
          {listing.category === 'part' ? 'Part' : listing.kind === 'rent' ? 'For rent' : 'For sale'}
        </span>
        {listing.photos.length > 1 && (
          <span className="absolute bottom-2 right-2 rounded-full bg-black/60 px-2 py-0.5 text-xs text-white">
            {listing.photos.length} photos
          </span>
        )}
      </div>
      <div className="p-3">
        <p className="font-bold text-blue-600">{formatPrice(listing)}</p>
        <h3 className="font-semibold truncate" dir="auto">{listing.title}</h3>
        <p className="text-sm text-gray-500 truncate">{listingFacts(listing).join(' · ')}</p>
      </div>
    </Link>
  );
}
