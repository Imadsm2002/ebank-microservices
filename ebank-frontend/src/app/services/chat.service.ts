import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../api.config';
import { ChatAnswer } from '../models/chat.model';

/** Appels à l'agent IA via la Gateway : /chat/** -> lb://EBANK-CHATBOT-SERVICE */
@Injectable({ providedIn: 'root' })
export class ChatService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/chat`;

  ask(message: string, conversationId: string): Observable<ChatAnswer> {
    return this.http.post<ChatAnswer>(this.url, { message, conversationId });
  }
}
