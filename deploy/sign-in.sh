# Signs in to a deployed application, as its screens do. Sourced by the checks; not meant to be run.

# The token the application asks to be sent back with every change (CSRF), read from a curl cookie jar.
token_of() { awk '$6 == "XSRF-TOKEN" { print $7 }' "$1"; }

# sign_in SITE JAR USERNAME PASSWORD [curl options...]: prints the status of the sign-in.
sign_in() {
    local site=$1 jar=$2 username=$3 password=$4
    shift 4
    curl --silent --output /dev/null --cookie "$jar" --cookie-jar "$jar" "$@" "$site/api/session"
    curl --silent --output /dev/null --write-out '%{http_code}' --cookie "$jar" --cookie-jar "$jar" "$@" \
        --header "X-XSRF-TOKEN: $(token_of "$jar")" \
        --data-urlencode "username=$username" --data-urlencode "password=$password" "$site/api/login"
}
