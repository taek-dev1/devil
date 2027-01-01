import { useCallback, useEffect, useState } from 'react';
import {
    Link,
    useNavigate,
    useOutletContext,
    useParams,
} from 'react-router';
import { RefreshCw } from 'lucide-react';
import { roomApi } from '../api/roomApi';
import { useRoomSocket } from '../hooks/useRoomSocket';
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

const connectionLabels = {
    connecting: '실시간 연결 중...',
    connected: '실시간 연결됨',
    retrying: '실시간 연결 재시도 중...',
    offline: '네트워크 연결이 끊어졌습니다.',
};

export default function RoomDetailPage() {
    const game = useOutletContext();
    const { roomId } = useParams();
    const navigate = useNavigate();

    const [refreshKey, setRefreshKey] = useState(0);
    const [result, setResult] = useState(null);
    const [leaving, setLeaving] = useState(false);
    const [leaveError, setLeaveError] = useState(null);
    const [inviteCopyStatus, setInviteCopyStatus] = useState(null);
    const [editingSettings, setEditingSettings] = useState(false);
    const [savingSettings, setSavingSettings] = useState(false);
    const [settingsError, setSettingsError] = useState(null);
    const [startingGame, setStartingGame] = useState(false);
    const [startError, setStartError] = useState(null);

    const enabled = game.id === 'blind-omok'
        && game.availableModes?.includes('player');

    const listPath = `/games/${game.id}/rooms`;
    const requestKey = `${roomId}:${refreshKey}`;

    const currentResult = result?.roomId === roomId
        ? result
        : null;

    const loading = currentResult === null;

    const refreshing = !loading
        && currentResult.key !== requestKey;

    const refreshRoom = useCallback(() => {
        setRefreshKey((key) => key + 1);
    }, []);

    // 대전방 정보 조회
    useEffect(() => {
        if (!enabled) return;

        const controller = new AbortController();

        roomApi.get(roomId, controller.signal)
            .then((room) => {
                if (!controller.signal.aborted) {
                    setResult({
                        key: requestKey,
                        roomId,
                        room,
                        error: null,
                        refreshError: null,
                    });
                }
            })
            .catch((error) => {
                if (controller.signal.aborted) return;

                const message =
                    error.message || '대전방 조회에 실패했습니다.';

                const accessLost = [401, 403, 404]
                    .includes(error.status);

                setResult((previous) => {
                    if (
                        !accessLost &&
                        previous?.roomId === roomId &&
                        previous.room?.joined
                    ) {
                        return {
                            ...previous,
                            key: requestKey,
                            refreshError: message,
                        };
                    }

                    return {
                        key: requestKey,
                        roomId,
                        room: null,
                        error: message,
                        refreshError: null,
                    };
                });
            });

        return () => controller.abort();
    }, [enabled, roomId, requestKey]);

    const room = currentResult?.room;

    const joined = Boolean(
        enabled
        && room?.roomId === roomId
        && room?.joined
        && room.gameId === game.id
    );

    const socketStatus = useRoomSocket(
        roomId,
        joined,
        refreshRoom
    );

    const mutationUnavailable =
        refreshing ||
        Boolean(currentResult?.refreshError) ||
        socketStatus === 'offline';

    const inviteLink =
        `${window.location.origin}${listPath}?invite=${encodeURIComponent(roomId)}`;

    const handleCopyInviteLink = async () => {
        try {
            await navigator.clipboard.writeText(inviteLink);
            setInviteCopyStatus('success');
        } catch {
            setInviteCopyStatus('failed');
        }
    };

    const canEditSettings = joined
        && room.host
        && room.status === 'WAITING';

    const handleUpdateSettings = async (event) => {
        event.preventDefault();

        if (
            !canEditSettings ||
            mutationUnavailable ||
            savingSettings ||
            leaving ||
            startingGame
        ) return;

        const form = new FormData(event.currentTarget);

        const settings = {
            turnTimeLimit: form.get('turnTimeLimit'),
            hintEnabled: form.get('hintEnabled') === 'on',
        };

        setSavingSettings(true);
        setSettingsError(null);

        try {
            await roomApi.updateSettings(roomId, settings);

            setEditingSettings(false);
            refreshRoom();
        } catch (error) {
            setSettingsError(
                error.message || '설정 변경에 실패했습니다.'
            );
        } finally {
            setSavingSettings(false);
        }
    };

    const canStartGame = joined
        && !mutationUnavailable
        && room.host
        && room.status === 'WAITING'
        && room.players.length === 2;

    const handleStartGame = async () => {
        if (
            !canStartGame ||
            startingGame ||
            leaving ||
            savingSettings ||
            editingSettings
        ) return;

        setStartingGame(true);
        setStartError(null);

        try {
            await roomApi.start(roomId);

            refreshRoom();
        } catch (error) {
            setStartError(
                error.message || '게임 시작에 실패했습니다.'
            );
        } finally {
            setStartingGame(false);
        }
    };

    const handleLeave = async () => {
        if (
            leaving ||
            savingSettings ||
            startingGame ||
            loading ||
            mutationUnavailable ||
            !joined ||
            room.status !== 'WAITING'
        ) return;

        if (room.host) {
            const confirmed = window.confirm(
                '방장이 나가면 대전방이 삭제됩니다. 나가시겠습니까?'
            );

            if (!confirmed) return;
        }

        setLeaving(true);
        setLeaveError(null);

        try {
            await roomApi.leave(roomId);

            navigate(listPath, { replace: true });
        } catch (error) {
            setLeaveError(
                error.message || '대전방 퇴장에 실패했습니다.'
            );
        } finally {
            setLeaving(false);
        }
    };

    return (
        <main className="page-content game-page">
            {joined ? (
                <button
                    className="ui-button game-back-link"
                    type="button"
                    disabled={
                        loading ||
                        mutationUnavailable ||
                        leaving ||
                        savingSettings ||
                        startingGame ||
                        room.status !== 'WAITING'
                    }
                    onClick={handleLeave}
                >
                    {leaving ? '나가는 중...' : '대전방 나가기'}
                </button>
            ) : (
                <Link
                    className="ui-button game-back-link"
                    to={listPath}
                >
                    대전방 목록 보기
                </Link>
            )}

            <div className="room-list-heading">
                <div>
                    <h1>{game.title}</h1>
                    <p>대전방</p>

                    {joined && (
                        <p role="status">
                            {connectionLabels[socketStatus]}
                        </p>
                    )}
                </div>

                <button
                    className="ui-button"
                    type="button"
                    disabled={
                        !enabled ||
                        loading ||
                        refreshing ||
                        leaving ||
                        savingSettings ||
                        startingGame
                    }
                    onClick={refreshRoom}
                >
                    <RefreshCw size={16} />
                    새로고침
                </button>
            </div>

            {currentResult?.refreshError && (
                <p className="ui-card room-action-error" role="alert">
                    최신 방 정보를 불러오지 못했습니다.
                    연결 상태를 확인해 주세요.
                </p>
            )}

            {leaveError && (
                <p className="ui-card room-action-error" role="alert">
                    {leaveError}
                </p>
            )}

            {!enabled ? (
                <p className="ui-card room-list-notice">
                    이용할 수 없는 대전방입니다.
                </p>
            ) : loading ? (
                <p className="ui-card room-list-notice">
                    대전방 정보를 불러오는 중입니다.
                </p>
            ) : currentResult.error ? (
                <p className="ui-card room-list-notice" role="alert">
                    {currentResult.error}
                </p>
            ) : !joined ? (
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

                        {canEditSettings && !editingSettings && (
                            <button
                                className="ui-button"
                                type="button"
                                disabled={
                                    mutationUnavailable ||
                                    leaving ||
                                    savingSettings ||
                                    startingGame
                                }
                                onClick={() => {
                                    setSettingsError(null);
                                    setEditingSettings(true);
                                }}
                            >
                                설정 변경
                            </button>
                        )}

                        {room.host && room.inviteCode && (
                            <>
                                <p>초대 코드: {room.inviteCode}</p>

                                <button
                                    className="ui-button"
                                    type="button"
                                    onClick={handleCopyInviteLink}
                                >
                                    초대 링크 복사
                                </button>

                                {inviteCopyStatus === 'success' && (
                                    <p role="status">
                                        초대 링크가 복사되었습니다.
                                    </p>
                                )}

                                {inviteCopyStatus === 'failed' && (
                                    <>
                                        <p>아래 링크를 직접 복사해 주세요.</p>
                                        <input
                                            aria-label="초대 링크"
                                            value={inviteLink}
                                            readOnly
                                            onFocus={(event) => event.target.select()}
                                            style={{ width: '100%' }}
                                        />
                                    </>
                                )}
                            </>
                        )}
                    </section>

                    {canEditSettings && editingSettings && (
                        <form
                            className="ui-card room-entry-form"
                            onSubmit={handleUpdateSettings}
                        >
                            <h2>대전방 설정 변경</h2>

                            <label>
                                턴 제한시간
                                <select
                                    name="turnTimeLimit"
                                    defaultValue={room.settings.turnTimeLimit}
                                    disabled={savingSettings}
                                >
                                    {Object.entries(timeLabels).map(([value, label]) => (
                                        <option key={value} value={value}>
                                            {label}
                                        </option>
                                    ))}
                                </select>
                            </label>

                            <label className="room-checkbox">
                                <input
                                    type="checkbox"
                                    name="hintEnabled"
                                    defaultChecked={room.settings.hintEnabled}
                                    disabled={savingSettings}
                                />
                                힌트 사용
                            </label>

                            {settingsError && (
                                <p className="room-action-error" role="alert">
                                    {settingsError}
                                </p>
                            )}

                            <div className="room-form-actions">
                                <button
                                    className="ui-button"
                                    type="button"
                                    disabled={savingSettings}
                                    onClick={() => {
                                        setEditingSettings(false);
                                        setSettingsError(null);
                                    }}
                                >
                                    취소
                                </button>

                                <button
                                    className="ui-button"
                                    type="submit"
                                    disabled={
                                        mutationUnavailable ||
                                        savingSettings ||
                                        leaving
                                    }
                                >
                                    {savingSettings
                                        ? '저장 중...'
                                        : '저장하기'}
                                </button>
                            </div>
                        </form>
                    )}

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

                        {room.host && room.status === 'WAITING' && (
                            <button
                                className="ui-button"
                                type="button"
                                disabled={
                                    !canStartGame ||
                                    startingGame ||
                                    leaving ||
                                    savingSettings ||
                                    editingSettings
                                }
                                onClick={handleStartGame}
                            >
                                {startingGame
                                    ? '시작 중...'
                                    : '게임 시작'}
                            </button>
                        )}

                        {room.status === 'PLAYING' && (
                            <p role="status">
                                게임이 시작되었습니다.
                            </p>
                        )}

                        {startError && (
                            <p className="room-action-error" role="alert">
                                {startError}
                            </p>
                        )}
                    </section>
                </div>
            )}
        </main>
    );
}