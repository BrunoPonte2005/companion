-- Estrutura inicial do banco do Companion (MySQL 8).
--
-- Gerada a partir das entidades JPA, exatamente como o Hibernate criava as
-- tabelas antes do Flyway. Num banco vazio, esta migração cria tudo. Num
-- banco que já tinha as tabelas (como o de produção), o Flyway faz o
-- baseline na versão 1 e não executa este arquivo.
--
-- Não altere este arquivo: mudanças no banco entram como uma nova migração
-- (V2__..., V3__...) nesta mesma pasta.

SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE `audit_logs` (
  `success` bit(1) NOT NULL,
  `actor_id` bigint DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `duration_ms` bigint NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `target_id` bigint DEFAULT NULL,
  `target_type` varchar(30) DEFAULT NULL,
  `action` varchar(60) NOT NULL,
  `target_username` varchar(60) DEFAULT NULL,
  `details` varchar(500) DEFAULT NULL,
  `error` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_audit_logs_created` (`created_at`),
  KEY `idx_audit_logs_actor` (`actor_id`),
  CONSTRAINT `fk_audit_logs_actor` FOREIGN KEY (`actor_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `course_subjects` (
  `semester` int NOT NULL,
  `course_id` bigint NOT NULL,
  `subject_id` bigint NOT NULL,
  PRIMARY KEY (`course_id`,`subject_id`),
  KEY `idx_course_subjects_subject` (`subject_id`),
  CONSTRAINT `fk_course_subjects_course` FOREIGN KEY (`course_id`) REFERENCES `courses` (`id`),
  CONSTRAINT `fk_course_subjects_subject` FOREIGN KEY (`subject_id`) REFERENCES `subjects` (`id`),
  CONSTRAINT `course_subjects_chk_1` CHECK ((`semester` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `courses` (
  `total_semesters` int NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `university_id` bigint NOT NULL,
  `name` varchar(120) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_courses_university_name` (`university_id`,`name`),
  CONSTRAINT `fk_courses_university` FOREIGN KEY (`university_id`) REFERENCES `universities` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `faqs` (
  `active` bit(1) NOT NULL,
  `display_order` int NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `updated_at` datetime(6) NOT NULL,
  `answer` text NOT NULL,
  `question` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_faqs_active_order` (`active`,`display_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `follows` (
  `created_at` datetime(6) NOT NULL,
  `followed_id` bigint NOT NULL,
  `follower_id` bigint NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_follows_follower_followed` (`follower_id`,`followed_id`),
  KEY `idx_follows_follower` (`follower_id`),
  KEY `idx_follows_followed` (`followed_id`),
  CONSTRAINT `fk_follows_followed` FOREIGN KEY (`followed_id`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_follows_follower` FOREIGN KEY (`follower_id`) REFERENCES `users` (`id`),
  CONSTRAINT `follows_chk_1` CHECK ((`follower_id` <> `followed_id`))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `post_comments` (
  `author_id` bigint NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `deleted_at` datetime(6) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `post_id` bigint NOT NULL,
  `content` text NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_post_comments_post` (`post_id`),
  KEY `idx_post_comments_author` (`author_id`),
  KEY `idx_post_comments_created_at` (`created_at`),
  KEY `idx_post_comments_deleted_at` (`deleted_at`),
  CONSTRAINT `fk_post_comments_author` FOREIGN KEY (`author_id`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_post_comments_post` FOREIGN KEY (`post_id`) REFERENCES `posts` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `post_likes` (
  `created_at` datetime(6) NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `post_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_likes_user_post` (`user_id`,`post_id`),
  KEY `idx_post_likes_post` (`post_id`),
  CONSTRAINT `fk_post_likes_post` FOREIGN KEY (`post_id`) REFERENCES `posts` (`id`),
  CONSTRAINT `fk_post_likes_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `post_saves` (
  `created_at` datetime(6) NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `post_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_saves_user_post` (`user_id`,`post_id`),
  KEY `idx_post_saves_post` (`post_id`),
  CONSTRAINT `fk_post_saves_post` FOREIGN KEY (`post_id`) REFERENCES `posts` (`id`),
  CONSTRAINT `fk_post_saves_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `post_subjects` (
  `post_id` bigint NOT NULL,
  `subject_id` bigint NOT NULL,
  PRIMARY KEY (`post_id`,`subject_id`),
  KEY `idx_post_subjects_subject` (`subject_id`),
  CONSTRAINT `fk_post_subjects_post` FOREIGN KEY (`post_id`) REFERENCES `posts` (`id`),
  CONSTRAINT `fk_post_subjects_subject` FOREIGN KEY (`subject_id`) REFERENCES `subjects` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `posts` (
  `author_id` bigint NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `deleted_at` datetime(6) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `title` varchar(128) NOT NULL,
  `content` text NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_posts_created_at` (`created_at`),
  KEY `idx_posts_author` (`author_id`),
  KEY `idx_posts_deleted_at` (`deleted_at`),
  CONSTRAINT `fk_posts_author` FOREIGN KEY (`author_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `reply_comments` (
  `author_id` bigint NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `deleted_at` datetime(6) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `reply_id` bigint NOT NULL,
  `content` varchar(256) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_reply_comments_reply` (`reply_id`),
  KEY `idx_reply_comments_author` (`author_id`),
  KEY `idx_reply_comments_deleted_at` (`deleted_at`),
  CONSTRAINT `fk_reply_comments_author` FOREIGN KEY (`author_id`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_reply_comments_reply` FOREIGN KEY (`reply_id`) REFERENCES `post_comments` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `reports` (
  `created_at` datetime(6) NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `post_comment_id` bigint DEFAULT NULL,
  `post_id` bigint DEFAULT NULL,
  `reporter_id` bigint NOT NULL,
  `reviewed_at` datetime(6) DEFAULT NULL,
  `reviewed_by_id` bigint DEFAULT NULL,
  `details` varchar(1024) DEFAULT NULL,
  `reason` enum('CONTEUDO_INADEQUADO','FORA_DO_TEMA','OUTRO','SPAM') NOT NULL,
  `status` enum('DISMISSED','PENDING','RESOLVED') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reports_reporter_post` (`reporter_id`,`post_id`),
  UNIQUE KEY `uk_reports_reporter_comment` (`reporter_id`,`post_comment_id`),
  KEY `idx_reports_status_created` (`status`,`created_at`),
  KEY `idx_reports_post` (`post_id`),
  KEY `idx_reports_comment` (`post_comment_id`),
  KEY `fk_reports_reviewer` (`reviewed_by_id`),
  CONSTRAINT `fk_reports_comment` FOREIGN KEY (`post_comment_id`) REFERENCES `post_comments` (`id`),
  CONSTRAINT `fk_reports_post` FOREIGN KEY (`post_id`) REFERENCES `posts` (`id`),
  CONSTRAINT `fk_reports_reporter` FOREIGN KEY (`reporter_id`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_reports_reviewer` FOREIGN KEY (`reviewed_by_id`) REFERENCES `users` (`id`),
  CONSTRAINT `reports_chk_1` CHECK ((((`post_id` is not null) and (`post_comment_id` is null)) or ((`post_id` is null) and (`post_comment_id` is not null))))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `subjects` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `university_id` bigint NOT NULL,
  `code` varchar(10) NOT NULL,
  `name` varchar(120) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_subjects_university_code` (`university_id`,`code`),
  CONSTRAINT `fk_subjects_university` FOREIGN KEY (`university_id`) REFERENCES `universities` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `tickets` (
  `author_id` bigint NOT NULL,
  `closed_at` datetime(6) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `responded_at` datetime(6) DEFAULT NULL,
  `responded_by_id` bigint DEFAULT NULL,
  `subject` varchar(120) NOT NULL,
  `message` varchar(2000) NOT NULL,
  `response` varchar(2000) DEFAULT NULL,
  `status` enum('ANSWERED','CLOSED','OPEN') NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_tickets_author_created` (`author_id`,`created_at`),
  KEY `idx_tickets_status_created` (`status`,`created_at`),
  KEY `fk_tickets_responder` (`responded_by_id`),
  CONSTRAINT `fk_tickets_author` FOREIGN KEY (`author_id`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_tickets_responder` FOREIGN KEY (`responded_by_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `universities` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `acronym` varchar(20) NOT NULL,
  `email_domain` varchar(100) DEFAULT NULL,
  `name` varchar(150) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_universities_acronym` (`acronym`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `user_avatars` (
  `updated_at` datetime(6) NOT NULL,
  `user_id` bigint NOT NULL,
  `content_type` varchar(30) NOT NULL,
  `data` longblob NOT NULL,
  PRIMARY KEY (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `user_subjects` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `subject_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `interest_type` enum('DOMINA','QUER_APRENDER') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_subjects_user_subject` (`user_id`,`subject_id`),
  KEY `idx_user_subjects_user` (`user_id`),
  KEY `idx_user_subjects_subject` (`subject_id`),
  CONSTRAINT `fk_user_subjects_subject` FOREIGN KEY (`subject_id`) REFERENCES `subjects` (`id`),
  CONSTRAINT `fk_user_subjects_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `users` (
  `semester` int DEFAULT NULL,
  `banner_color` varchar(7) DEFAULT NULL,
  `course_id` bigint DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `deleted_at` datetime(6) DEFAULT NULL,
  `email_verified_at` datetime(6) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `onboarding_completed_at` datetime(6) DEFAULT NULL,
  `terms_accepted_at` datetime(6) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `banner_style` varchar(20) DEFAULT NULL,
  `terms_version` varchar(20) DEFAULT NULL,
  `registration_number` varchar(30) DEFAULT NULL,
  `username` varchar(30) DEFAULT NULL,
  `name` varchar(64) DEFAULT NULL,
  `firebase_uid` varchar(128) DEFAULT NULL,
  `email` varchar(150) NOT NULL,
  `avatar_url` varchar(500) DEFAULT NULL,
  `bio` varchar(512) DEFAULT NULL,
  `role` enum('ADMIN','USER') NOT NULL,
  `status` enum('ACTIVE','DELETED','SUSPENDED') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_email` (`email`),
  UNIQUE KEY `uk_users_firebase_uid` (`firebase_uid`),
  UNIQUE KEY `uk_users_username` (`username`),
  UNIQUE KEY `uk_users_registration_number` (`registration_number`),
  KEY `idx_users_status` (`status`),
  KEY `idx_users_name` (`name`),
  KEY `fk_users_course` (`course_id`),
  CONSTRAINT `fk_users_course` FOREIGN KEY (`course_id`) REFERENCES `courses` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET FOREIGN_KEY_CHECKS = 1;
