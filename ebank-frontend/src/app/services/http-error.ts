import { HttpErrorResponse } from '@angular/common/http';

/** Transforme une erreur HTTP en message lisible. */
export function httpErrorMessage(err: unknown): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) {
      return 'Impossible de joindre la Gateway (http://localhost:8888). Les micro-services sont-ils démarrés ?';
    }
    if (err.status === 503) {
      return 'Service indisponible (503) : le micro-service n\'est pas encore enregistré dans Eureka, réessayez dans 30 s.';
    }
    const detail = typeof err.error === 'object' && err.error?.message ? ` : ${err.error.message}` : '';
    return `Erreur HTTP ${err.status}${detail}`;
  }
  return String(err);
}
