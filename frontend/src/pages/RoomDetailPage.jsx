import { useEffect, useState } from 'react';
import { Link, useOutletContext, useParams } from 'react-router';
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

export default function RoomDetailPage() {
    const game = useOutletContext();
    const { roomId } = useParams();

    const [refreshKey, setRefreshKey] = useState(0);
    const [result, setResult] = useState(null);

    const enabled = game.id === 'blind-omok'
        && game.availableModes?.includes('player');

    const requestKey = `${roomId}:${refreshKey}`;
    const loading = result?.key !== requestKey;

    useEffect(() => {
        if (!enabled) return;

        const controller = new AbortController();

        roomApi.get(roomId, controller.signal)
            .then((room) => {
                if (!controller.signal.aborted) {
                    setResult({
                        key: requestKey,
                        room,
                        error: null,
                    });
                }
            })
            .catch((error) => {
                if (!controller.signal.aborted) {
                    setResult({
                        key: requestKey,
                        room: null,
                        error: error.message,
                    });
                }
            });

        return () => controller.abort();
    }, [enabled, roomId, requestKey]);

    const room = result?.room;

    return (
        <main className="page-content game-page">
            <Link
                className="ui-button game-back-link"
                to={`/games/${game.id}/rooms`}
            >
                대전방 목록 보기
            </Link>

            <div className="room-list-heading">
                <div>
                    <h1>{game.title}</h1>
                    <p>대전방</p>
                </div>

                <button
                    className="ui-button"
                    type="button"
                    disabled={!enabled || loading}
                    onClick={() => setRefreshKey((key) => key + 1)}
                >
                    <RefreshCw size={16} />
                    새로고침
                </button>
            </div>

            {!enabled ? (
                <p className="ui-card room-list-notice">
                    이용할 수 없는 대전방입니다.
                </p>
            ) : loading ? (
                <p className="ui-card room-list-notice">
                    대전방 정보를 불러오는 중입니다.
                </p>
            ) : result.error ? (
                <p className="ui-card room-list-notice" role="alert">
                    {result.error}
                </p>
            ) : !room.joined || room.gameId !== game.id ? (
                <p className="ui-card room-list-notice">
                    참여 중인 대전방이 아닙니다.
                </p>
            ) : (
                <div className="room-list">
                    <section className="ui-card room-list-item">
                        <div className="room-list-item-heading">
                            <h2>{room.roomName}</h2>

                            <span
                                className="room-state"
                                data-status={room.status}
                            >
                                {statusLabels[room.status]}
                            </span>
                        </div>

                        <div className="room-list-details">
                            <span>
                                {room.visibility === 'PUBLIC'
                                    ? '공개방'
                                    : '비공개방'}
                            </span>
                            <span>
                                제한시간 {timeLabels[room.settings.turnTimeLimit]}
                            </span>
                            <span>
                                힌트 {room.settings.hintEnabled ? 'ON' : 'OFF'}
                            </span>
                        </div>

                        {room.host && room.inviteCode && (
                            <>
                                <p>방 ID: {room.roomId}</p>
                                <p>초대 코드: {room.inviteCode}</p>
                            </>
                        )}
                    </section>

                    <section className="ui-card room-list-item">
                        <h2>참여자 {room.players.length}/2</h2>

                        {room.players.map((player, index) => (
                            <p key={index}>
                                {player.displayName}
                                {player.host && ' (방장)'}
                                {player.me && ' (나)'}
                                {player.guest && ' (비회원)'}
                            </p>
                        ))}

                        {room.players.length < 2 && (
                            <p>상대방 입장 대기 중...</p>
                        )}
                    </section>
                </div>
            )}
        </main>
    );
}