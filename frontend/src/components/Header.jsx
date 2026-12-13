import { LayoutGrid, UserRound } from 'lucide-react';
import { Link, NavLink } from 'react-router';

function Header({ user, onLogin, onLogout }) {
    return (
        <header className="site-header">
            <div className="site-header-inner">
                <Link className="site-brand" to="/" aria-label="DEVIL 홈">
                    <img className="site-brand-mark" src="/favicon.svg" alt="" />
                    <span>DEVIL</span>
                </Link>

                <div className="site-header-actions">
                    <nav aria-label="주 메뉴">
                        <NavLink className="ui-button site-nav-link"
                                 to="/"
                                 aria-label="게임 목록"
                                 end
                        >
                            <LayoutGrid size={16} aria-hidden="true" />
                            <span className="site-nav-label">게임 목록</span>
                        </NavLink>
                    </nav>

                    <div className="site-auth">
                        {user ? (
                            <>
                                <div className="site-user">
                                    {user.profileImageUrl ? (
                                        <img
                                            className="site-user-avatar"
                                            src={user.profileImageUrl}
                                            alt=""
                                        />
                                    ) : (
                                        <UserRound size={20} aria-hidden="true" />
                                    )}

                                    <span className="site-user-name">
                                        {user.name}
                                    </span>
                                </div>

                                <button
                                    type="button"
                                    className="ui-button site-logout-button"
                                    onClick={onLogout}
                                >
                                    로그아웃
                                </button>
                            </>
                        ) : (
                            <button
                                type="button"
                                className="ui-button site-login-button"
                                onClick={onLogin}
                                disabled={!onLogin}
                            >
                                Google 로그인
                            </button>
                        )}
                    </div>
                </div>
            </div>
        </header>
    );
}

export default Header;