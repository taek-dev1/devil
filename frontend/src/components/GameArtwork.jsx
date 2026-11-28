import { Gamepad2 } from 'lucide-react';

function GameArtwork({ game, className = 'game-card-media', size = 48, featured = false }) {
    const GameIcon = game.icon || Gamepad2;

    return (
        <div className={className} data-tone={game.artworkTone}>
            {game.image ? (
                <img src={game.image} alt={featured ? game.imageAlt ?? '' : ''} loading={featured ? 'eager' : 'lazy'} />
            ) : (
                <GameIcon size={size} strokeWidth={1.5} aria-hidden="true" />
            )}
        </div>
    );
}

export default GameArtwork;
