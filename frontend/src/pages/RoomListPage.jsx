import { useEffect, useState } from 'react';
import { RefreshCw, Plus, LockKeyhole } from 'lucide-react';
import { roomApi } from '../api/roomApi';
import {
    CreateRoomForm,
    PrivateRoomJoinForm,
} from './RoomEntryForms';
import './RoomListPage.css';
import { useNavigate, useSearchParams } from 'react-router';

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

    const [activeForm, setActiveForm] = useState(null);
    const [pending, setPending] = useState(false);
    const [actionError, setActionError] = useState(null);
    const navigate = useNavigate();
    const [searchParams, setSearchParams] = useSearchParams();

    const inviteRoomId = searchParams.get('invite')?.trim() || '';
    const displayedForm = inviteRoomId ? 'private' : activeForm;

    const openRoom = (roomId) => {
        navigate(`/games/${game.id}/rooms/${roomId}`);
    };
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

    const clearInvite = () => {
        if (!searchParams.has('invite')) return;

        const next = new URLSearchParams(searchParams);
        next.delete('invite');

        setSearchParams(next, { replace: true });
    };

    const openForm = (form) => {
        clearInvite();
        setActionError(null);
        setActiveForm(form);
    };

    const closeForm = () => {
        clearInvite();
        setActionError(null);
        setActiveForm(null);
    };

    const performAction = async (action) => {
        if (pending) return;

        setPending(true);
        setActionError(null);

        try {
            const room = await action();

            openRoom(room.roomId);
        } catch (error) {
            setActionError(
                error.message || '요청에 실패했습니다.'
            );
        } finally {
            setPending(false);
        }
    };

    const handleCreate = (data) => {
        return performAction(() => roomApi.create(data));
    };

    const handleJoin = (roomId, inviteCode = null) => {
        return performAction(() => roomApi.join(roomId, inviteCode));
    };

    return (
        <main className="page-content game-page room-list-page">
            {backLink}

            <div className="room-list-heading">
                <div>
                    <h1>{game.title}</h1>
                    <p>대전방 목록</p>
                </div>

                <div className="room-list-actions">
                    <button
                        className="ui-button"
                        type="button"
                        disabled={pending}
                        onClick={() => openForm('create')}
                    >
                        <Plus size={16} />
                        방 만들기
                    </button>

                    <button
                        className="ui-button"
                        type="button"
                        disabled={pending}
                        onClick={() => openForm('private')}
                    >
                        <LockKeyhole size={16} />
                        비공개방 입장
                    </button>

                    <button
                        className="ui-button"
                        type="button"
                        disabled={loading || pending}
                        onClick={() => setRefreshKey((key) => key + 1)}
                    >
                        <RefreshCw size={16} />
                        새로고침
                    </button>
                </div>
            </div>

            {displayedForm === 'create' && (
                <CreateRoomForm
                    gameId={gameId}
                    pending={pending}
                    onCreate={handleCreate}
                    onCancel={closeForm}
                />
            )}

            {displayedForm === 'private' && (
                <PrivateRoomJoinForm
                    inviteRoomId={inviteRoomId}
                    pending={pending}
                    onJoin={handleJoin}
                    onCancel={closeForm}
                />
            )}

            {actionError && (
                <p className="ui-card room-action-error" role="alert">
                    {actionError}
                </p>
            )}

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

                            <div className="room-list-item-actions">
                                <button
                                    className="ui-button"
                                    type="button"
                                    disabled={
                                        pending ||
                                        (!room.joined && (
                                            room.status !== 'WAITING' ||
                                            room.players.length >= 2
                                        ))
                                    }
                                    onClick={() => {
                                        if (room.joined) {
                                            openRoom(room.roomId);
                                        } else {
                                            handleJoin(room.roomId);
                                        }
                                    }}
                                >
                                    {room.joined
                                        ? '방으로 이동'
                                        : room.status !== 'WAITING' || room.players.length >= 2
                                            ? '입장 불가'
                                            : '입장하기'}
                                </button>
                            </div>
                        </article>
                    ))}
                </div>
            )}
        </main>
    );
}