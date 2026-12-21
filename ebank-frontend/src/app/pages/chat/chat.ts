import { Component, ElementRef, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ChatMessage } from '../../models/chat.model';
import { ChatService } from '../../services/chat.service';
import { httpErrorMessage } from '../../services/http-error';

/**
 * Chat avec l'agent IA (ebank-chatbot-service : Spring AI + OpenAI + outils MCP).
 * Un conversationId par onglet : l'agent garde la mémoire de la conversation.
 */
@Component({
  selector: 'app-chat',
  imports: [FormsModule],
  templateUrl: './chat.html',
  styleUrl: './chat.css',
})
export class Chat {
  private readonly chatService = inject(ChatService);
  private readonly scroller = viewChild<ElementRef<HTMLElement>>('scroller');

  protected conversationId = this.newConversationId();
  protected readonly messages = signal<ChatMessage[]>([]);
  protected readonly loading = signal(false);
  protected question = '';

  protected readonly suggestions = [
    'Quels sont les clients de la banque ?',
    'Quels sont les comptes de Hassan et son solde total ?',
    'Quel client a le plus d\'argent ?',
    'Ouvre un compte épargne de 5000 MAD pour Imane.',
  ];

  protected send(text: string = this.question): void {
    const message = text.trim();
    if (!message || this.loading()) {
      return;
    }
    this.question = '';
    this.push({ role: 'user', text: message });
    this.loading.set(true);

    this.chatService.ask(message, this.conversationId).subscribe({
      next: (res) => {
        this.push({ role: 'agent', text: res.answer });
        this.loading.set(false);
      },
      error: (err) => {
        this.push({ role: 'error', text: httpErrorMessage(err) });
        this.loading.set(false);
      },
    });
  }

  protected reset(): void {
    this.messages.set([]);
    this.conversationId = this.newConversationId();
  }

  private push(m: ChatMessage): void {
    this.messages.update((list) => [...list, m]);
    // Faire défiler jusqu'au dernier message après le rendu
    setTimeout(() => {
      const el = this.scroller()?.nativeElement;
      if (el) {
        el.scrollTop = el.scrollHeight;
      }
    });
  }

  private newConversationId(): string {
    return 'web-' + Math.random().toString(36).slice(2, 10);
  }
}
