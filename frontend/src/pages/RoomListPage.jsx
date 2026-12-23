import { useEffect, useState } from 'react';
import { RefreshCw } from 'lucide-react';
import { roomApi } from '../api/roomApi';
import './RoomListPage.css';

const timeLabels = {
    THIRTY_SECONDS: '30초',
    SIXTY_SECONDS: '60초',
    NINETY_SECONDS: '90초',
    UNLIMITED: '무제한',
};

const statusLabels = {
    WAITING: '대기 중',
    PLAYING: '게임 중',
    FINISHED: '종료',
};

export default function RoomListPage({ game, backLink }) {
    const [refreshKey, setRefreshKey] = useState(0);
    const [result, setResult] = useState(null);

    const gameId = game.id;
    const requestKey = `${gameId}:${refreshKey}`;
    const loading = result?.key !== requestKey;

    useEffect(() => {
        const controller = new AbortController();

        roomApi.list(gameId, controller.signal)
            .then((rooms) => {
                if (!controller.signal.aborted) {
                    setResult({
                        key: requestKey,
                        rooms,
                        error: null,
                    });
                }
            })
            .catch((error) => {
                if (!controller.signal.aborted) {
                    setResult({
                        key: requestKey,
                        rooms: [],
                        error: error.message || '목록 조회에 실패했습니다.',
                    });
                }
            });

        return () => controller.abort();
    }, [gameId, requestKey]);

    return (
        <main className="page-content game-page room-list-page">
            {backLink}

            <div className="room-list-heading">
                <div>
                    <h1>{game.title}</h1>
                    <p>대전방 목록</p>
                </div>

                <button
                    className="ui-button"
                    type="button"
                    disabled={loading}
                    onClick={() => setRefreshKey((key) => key + 1)}
                >
                    <RefreshCw size={16} />
                    새로고침
                </button>
            </div>

            {loading ? (
                <p className="ui-card room-list-notice" role="status">
                    대전방을 불러오는 중입니다.
                </p>
            ) : result.error ? (
                <p className="ui-card room-list-notice" role="alert">
                    {result.error}
                </p>
            ) : result.rooms.length === 0 ? (
                <p className="ui-card room-list-notice" role="status">
                    현재 생성된 공개 대전방이 없습니다.
                </p>
            ) : (
                <div className="room-list">
                    {result.rooms.map((room) => (
                        <article
                            className="ui-card room-list-item"
                            key={room.roomId}
                        >
                            <div className="room-list-item-heading">
                                <h2>{room.roomName}</h2>

                                <span
                                    className="room-state"
                                    data-status={room.status}
                                >
                                    {statusLabels[room.status] || room.status}
                                </span>
                            </div>

                            <div className="room-list-details">
                                <span>인원 {room.players.length}/2</span>
                                <span>
                                    제한시간 {timeLabels[room.settings.turnTimeLimit]}
                                </span>
                                <span>
                                    힌트 {room.settings.hintEnabled ? 'ON' : 'OFF'}
                                </span>
                            </div>
                        </article>
                    ))}
                </div>
            )}
        </main>
    );
}