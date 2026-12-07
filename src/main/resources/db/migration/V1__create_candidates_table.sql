CREATE TABLE candidates (
                            id UUID PRIMARY KEY,
                            first_name VARCHAR(100) NOT NULL,
                            last_name VARCHAR(100) NOT NULL,
                            email VARCHAR(255) NOT NULL UNIQUE,
                            phone VARCHAR(30),
                            current_role_title VARCHAR(150),
                            years_of_experience INT NOT NULL DEFAULT 0,
                            status VARCHAR(50) NOT NULL,
                            resume_url VARCHAR(500),
                            deleted BOOLEAN NOT NULL DEFAULT FALSE,
                            created_at TIMESTAMP WITH TIME ZONE NOT NULL,
                            updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE candidate_skills (
                                  candidate_id UUID NOT NULL REFERENCES candidates(id) ON DELETE CASCADE,
                                  skill VARCHAR(100) NOT NULL,
                                  PRIMARY KEY (candidate_id, skill)
);

-- Indexes to optimize search and multi-criteria filtering
CREATE INDEX idx_candidates_status ON candidates(status);
CREATE INDEX idx_candidates_experience ON candidates(years_of_experience);
CREATE INDEX idx_candidates_deleted ON candidates(deleted);
CREATE INDEX idx_candidate_skills_skill ON candidate_skills(skill);
