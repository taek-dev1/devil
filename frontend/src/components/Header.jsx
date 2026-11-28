import { LayoutGrid } from 'lucide-react';
import { Link, NavLink } from 'react-router';

function Header() {
    return (
        <header className="site-header">
            <div className="site-header-inner">
                <Link className="site-brand" to="/" aria-label="DEVIL 홈">
                    <img className="site-brand-mark" src="/favicon.svg" alt="" />
                    <span>DEVIL</span>
                </Link>
                <nav aria-label="주 메뉴">
                    <NavLink className="ui-button site-nav-link" to="/" end><LayoutGrid size={16} aria-hidden="true" />게임 목록</NavLink>
                </nav>
            </div>
        </header>
    );
}

export default Header;
