export interface ChatMessage {
  role: 'user' | 'agent' | 'error';
  text: string;
}

export interface ChatAnswer {
  conversationId: string;
  answer: string;
}
