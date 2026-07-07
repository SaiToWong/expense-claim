export function fmtTime(v?: string | null): string {
  if (!v) return '-';
  const date = new Date(v);
  return Number.isNaN(date.getTime()) ? '-' : date.toLocaleString();
}
