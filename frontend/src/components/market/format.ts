import { Listing } from '../../types';

export function formatPrice(listing: Pick<Listing, 'price' | 'currency' | 'kind' | 'rentPeriod'>): string {
  const amount = new Intl.NumberFormat(undefined, { maximumFractionDigits: 0 }).format(listing.price);
  const per = listing.kind === 'rent' && listing.rentPeriod ? ` / ${listing.rentPeriod}` : '';
  return `${amount} ${listing.currency}${per}`;
}

export function listingFacts(listing: Listing): string[] {
  if (listing.category === 'car') {
    return [
      listing.year ? String(listing.year) : '',
      listing.mileageKm != null ? `${new Intl.NumberFormat().format(listing.mileageKm)} km` : '',
      listing.city,
    ].filter(Boolean);
  }
  const fits = [listing.fitsMake, listing.fitsModel].filter(Boolean).join(' ');
  return [
    listing.partType ? capitalize(listing.partType) : '',
    listing.condition ? capitalize(listing.condition) : '',
    fits ? `Fits ${fits}` : '',
    listing.city,
  ].filter(Boolean);
}

export function capitalize(value: string): string {
  return value.charAt(0).toUpperCase() + value.slice(1);
}

/** wa.me wants the number in international form with digits only. */
export function whatsappLink(phone: string, text: string): string {
  return `https://wa.me/${phone.replace(/\D/g, '')}?text=${encodeURIComponent(text)}`;
}
