import { useId, useRef } from 'react';
import { ChevronRight, Play, X } from 'lucide-react';
import GameArtwork from './GameArtwork';
import GameModeLinks from './GameModeLinks';

export default function GameLaunch({ game }) {
    const headingId = useId();
    const dialog = useRef(null);
    const trigger = useRef(null);

    return (
        <div className="game-launch">
            <div className="game-launch-inner">
                <div className="game-launch-identity">
                    <GameArtwork game={game} className="game-card-media game-launch-artwork" size={19} />
                    <span>{game.title}</span>
                </div>
                <button ref={trigger} className="ui-button ui-button--primary game-launch-trigger" type="button" aria-haspopup="dialog" onClick={() => dialog.current.showModal()}>
                    <Play size={15} aria-hidden="true" />게임 시작<ChevronRight size={16} aria-hidden="true" />
                </button>
            </div>
            <dialog
                ref={dialog}
                className="game-launch-dialog"
                aria-labelledby={headingId}
                onClose={() => trigger.current?.focus({ preventScroll: true })}
                onClick={(event) => {
                    if (event.target === event.currentTarget) dialog.current.close();
                }}
            >
                <div className="game-launch-content">
                    <div className="game-launch-heading">
                        <h2 id={headingId}>대전 모드 선택</h2>
                        <button className="ui-button game-launch-close" type="button" aria-label="대전 모드 닫기" onClick={() => dialog.current.close()}>
                            <X size={20} aria-hidden="true" />
                        </button>
                    </div>
                    <GameModeLinks game={game} inDialog />
                </div>
            </dialog>
        </div>
    );
}
