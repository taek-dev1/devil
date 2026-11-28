import { ChevronRight } from 'lucide-react';
import { Link } from 'react-router';
import { gamePath, playModes } from '../data/playModes';

export default function GameModeLinks({ game, inDialog = false }) {
    return (
        <div className="game-card-buttons">
            {playModes.map(({ id, path, label, Icon }) => {
                const content = (
                    <>
                        <span className="game-mode-symbol"><Icon className="game-mode-icon" size={17} aria-hidden="true" /></span>
                        <span>{label}</span>
                    </>
                );
                return game.availableModes?.includes(id) ? (
                    <Link key={id} className="ui-button game-mode-ready" to={gamePath(game.id) + '/' + path}>
                        {content}{inDialog && <ChevronRight className="game-mode-chevron" size={17} aria-hidden="true" />}
                    </Link>
                ) : (
                    <span key={id} className="game-mode-unavailable">
                        {content}<small className="game-mode-badge">준비 중</small>
                    </span>
                );
            })}
        </div>
    );
}
