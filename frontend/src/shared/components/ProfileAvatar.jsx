export default function ProfileAvatar({ user, className = '' }) {
  const initials = user?.name?.trim()?.slice(0, 1)?.toUpperCase() || '?'

  return (
    <span className={`profile-avatar ${className}`.trim()} aria-hidden="true">
      {user?.profileImageUrl
        ? <img src={user.profileImageUrl} alt="" />
        : initials}
    </span>
  )
}
