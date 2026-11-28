import { ArrowUpRight } from 'lucide-react';
import { Link } from 'react-router';
import { gamePath } from '../data/playModes';
import { getCategoryTone } from '../data/gameCategories';
import GameArtwork from './GameArtwork';
import GameModeLinks from './GameModeLinks';

export default function GameCard({ game }) {
    return (
        <article className="game-card ui-card">
            <Link className="game-card-main" to={gamePath(game.id)}>
                <GameArtwork game={game} />
                <span className="category-tag game-card-category" data-category={getCategoryTone(game.category)}>{game.category}</span>
                <div className="game-card-content">
                    <h2>{game.title}<ArrowUpRight size={19} className="game-card-arrow" aria-hidden="true" /></h2>
                    <p>{game.description}</p>
                </div>
            </Link>
            <GameModeLinks game={game} />
        </article>
    );
}
