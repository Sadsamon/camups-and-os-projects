package edu.example.campus.ws;

import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.ServerEndpoint;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Public, read-only demonstration channel: titles only, no student personal data. */
@ServerEndpoint("/ws/announcements")
public class AnnouncementSocket {
    private static final Set<Session> CLIENTS = ConcurrentHashMap.newKeySet();
    @OnOpen public void open(Session s) { CLIENTS.add(s); }
    @OnClose public void close(Session s) { CLIENTS.remove(s); }
    @OnError public void error(Session s, Throwable error) { CLIENTS.remove(s); }

    public static void broadcastTitle(String title) {
        for (Session s : CLIENTS) {
            if (s.isOpen()) {
                try {
                    s.getAsyncRemote().sendText("New announcement: " + title);
                } catch (RuntimeException ignored) {
                    // Best effort, not delivery acknowledgement or durable messaging.
                    CLIENTS.remove(s);
                }
            }
        }
    }
}
