const clubZone = 'America/Toronto';
const clubDateTime = new Intl.DateTimeFormat('fr-CA', {
  timeZone: clubZone, dateStyle: 'long', timeStyle: 'short',
});
const clubDate = new Intl.DateTimeFormat('en-CA', {
  timeZone: clubZone, year: 'numeric', month: '2-digit', day: '2-digit',
});
const clubOffset = new Intl.DateTimeFormat('en-CA', { timeZone: clubZone, timeZoneName: 'longOffset' });

export function formatClubTime(value: string): string {
  return clubDateTime.format(new Date(value));
}

export function todayAtClub(): string {
  const parts = clubDate.formatToParts();
  return ['year', 'month', 'day'].map(type => parts.find(part => part.type === type)!.value).join('-');
}

export function clubTimeWithOffset(local: string): string {
  const offsetAt = (epoch: number) => clubOffset.formatToParts(epoch)
    .find(part => part.type === 'timeZoneName')!.value.slice(3);
  const asUtc = Date.parse(`${local}Z`);
  if (!Number.isFinite(asUtc)) throw new Error('Saisissez une date et une heure valides.');

  // Check both possible offsets when clocks change. The first occurrence wins if the hour repeats.
  const day = 86_400_000;
  for (const offset of new Set([offsetAt(asUtc - day), offsetAt(asUtc + day)])) {
    const candidate = `${local}${offset}`;
    if (offsetAt(Date.parse(candidate)) === offset) return candidate;
  }
  throw new Error('Cette heure locale est sautée lors du passage à l’heure d’été.');
}
