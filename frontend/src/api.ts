export interface SystemInfo {
  name: string;
  version: string;
  serverTimeUtc: string;
  defaultTimezone: string;
  localTimeInDefaultZone: string;
  aiProvider: string;
}

export async function fetchSystemInfo(): Promise<SystemInfo> {
  const response = await fetch('/api/v1/system/info', { headers: { Accept: 'application/json' } });
  if (!response.ok) {
    throw new Error(`HTTP ${response.status}`);
  }
  return (await response.json()) as SystemInfo;
}
