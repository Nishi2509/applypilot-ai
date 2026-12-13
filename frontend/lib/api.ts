import { clearSession, getSession } from "./session";
const baseUrl = process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080/api/v1";
export class ApiError extends Error { constructor(message: string, public status: number) { super(message); } }
function requireSession(path: string) {
  const session = getSession();
  if (!path.startsWith("/auth/") && !session?.accessToken) throw new ApiError("Sign in to continue.", 401);
  return session;
}

async function requestError(response: Response, hadSession: boolean, fallback: string): Promise<never> {
  if (hadSession && (response.status === 401 || response.status === 403)) {
    clearSession();
    throw new ApiError("Your sign-in expired. Sign in again, then retry.", response.status);
  }
  const body = await response.json().catch(() => null);
  throw new ApiError(body?.detail ?? fallback, response.status);
}

export async function api<T>(path: string, options: RequestInit = {}): Promise<T> {
  const session = requireSession(path);
  const headers = new Headers(options.headers);
  headers.set("Content-Type", "application/json");
  if (session?.accessToken) headers.set("Authorization", `Bearer ${session.accessToken}`);
  const response = await fetch(`${baseUrl}${path}`, { ...options, headers });
  if (!response.ok) return requestError(response, Boolean(session?.accessToken), "The request could not be completed.");
  return response.status === 204 ? (undefined as T) : response.json() as Promise<T>;
}

export async function apiUpload<T>(path: string, form: FormData): Promise<T> {
  const session = requireSession(path);
  const headers = new Headers();
  if (session?.accessToken) headers.set("Authorization", `Bearer ${session.accessToken}`);
  const response = await fetch(`${baseUrl}${path}`, { method: "POST", body: form, headers });
  if (!response.ok) return requestError(response, Boolean(session?.accessToken), "The upload could not be completed.");
  return response.json() as Promise<T>;
}

export async function apiBlob(path: string): Promise<Blob> {
  const session = requireSession(path);
  const headers = new Headers();
  if (session?.accessToken) headers.set("Authorization", `Bearer ${session.accessToken}`);
  const response = await fetch(`${baseUrl}${path}`, { headers });
  if (!response.ok) return requestError(response, Boolean(session?.accessToken), "The download could not be completed.");
  return response.blob();
}
