import { useEffect, useState } from 'react';

export function useRoomSocket(roomId, enabled, onRoomChanged) {
    const [status, setStatus] = useState('connecting');

    useEffect(() => {
        if (!enabled || !roomId) return;

        let disposed = false;
        let socket = null;
        let retryTimer = null;
        let connectionTimer = null;
        let retryCount = 0;

        const protocol = window.location.protocol === 'https:'
            ? 'wss:'
            : 'ws:';

        const url =
            `${protocol}//${window.location.host}/ws/rooms/${encodeURIComponent(roomId)}`;

        function clearRetryTimer() {
            if (retryTimer !== null) {
                window.clearTimeout(retryTimer);
                retryTimer = null;
            }
        }

        function clearConnectionTimer() {
            if (connectionTimer !== null) {
                window.clearTimeout(connectionTimer);
                connectionTimer = null;
            }
        }

        function closeSocket() {
            clearConnectionTimer();

            if (!socket) return;

            const current = socket;
            socket = null;

            current.onmessage = null;
            current.onerror = null;
            current.onclose = null;

            if (
                current.readyState === WebSocket.OPEN ||
                current.readyState === WebSocket.CONNECTING
            ) {
                current.close();
            }
        }

        function scheduleRetry() {
            if (disposed || retryTimer !== null) return;

            if (!navigator.onLine) {
                setStatus('offline');
                return;
            }

            setStatus('retrying');

            const delay = Math.min(
                1000 * 2 ** Math.min(retryCount, 4),
                15000
            );

            retryCount += 1;

            retryTimer = window.setTimeout(() => {
                retryTimer = null;
                connect();
            }, delay);
        }

        function handleFailure(connection) {
            if (disposed || socket !== connection) return;

            closeSocket();
            onRoomChanged();
            scheduleRetry();
        }

        function connect() {
            if (disposed || socket) return;

            if (!navigator.onLine) {
                setStatus('offline');
                return;
            }

            setStatus(
                retryCount === 0 ? 'connecting' : 'retrying'
            );

            try {
                socket = new WebSocket(url);
            } catch {
                onRoomChanged();
                scheduleRetry();
                return;
            }

            const current = socket;

            connectionTimer = window.setTimeout(() => {
                handleFailure(current);
            }, 8000);

            current.onmessage = (event) => {
                if (disposed || socket !== current) return;

                try {
                    const message = JSON.parse(event.data);

                    if (message.type === 'CONNECTED') {
                        clearConnectionTimer();

                        retryCount = 0;
                        setStatus('connected');

                        onRoomChanged();
                    }

                    if (message.type === 'ROOM_CHANGED') {
                        onRoomChanged();
                    }
                } catch {
                    console.warn(
                        'WebSocket 메시지를 읽을 수 없습니다.'
                    );
                }
            };

            current.onerror = () => {
                handleFailure(current);
            };

            current.onclose = () => {
                handleFailure(current);
            };
        }

        function handleOffline() {
            if (disposed) return;

            clearRetryTimer();
            closeSocket();

            setStatus('offline');
        }

        function handleOnline() {
            if (disposed) return;

            clearRetryTimer();
            retryCount = 0;

            connect();
        }

        window.addEventListener('offline', handleOffline);
        window.addEventListener('online', handleOnline);

        retryTimer = window.setTimeout(() => {
            retryTimer = null;
            connect();
        }, 0);

        return () => {
            disposed = true;

            clearRetryTimer();
            closeSocket();

            window.removeEventListener('offline', handleOffline);
            window.removeEventListener('online', handleOnline);
        };
    }, [roomId, enabled, onRoomChanged]);

    return enabled ? status : 'idle';
}