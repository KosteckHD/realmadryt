CREATE TABLE user_selected_movies (
    user_id bigint NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    movie_id bigint NOT NULL REFERENCES movies(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, movie_id)
);

CREATE INDEX user_selected_movies_movie_idx ON user_selected_movies(movie_id);
