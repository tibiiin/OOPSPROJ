
CREATE DATABASE IF NOT EXISTS movie_ticket_system;


USE movie_ticket_system;


CREATE TABLE IF NOT EXISTS `users` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `username` VARCHAR(50) NOT NULL UNIQUE,
  `password` VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS `movies` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `title` VARCHAR(100) NOT NULL,
  `genre` VARCHAR(50),
  `duration_minutes` INT,
  `poster_url` VARCHAR(255) 
);


CREATE TABLE IF NOT EXISTS `shows` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `movie_id` INT,
  `show_time` DATETIME NOT NULL,
  `total_seats` INT DEFAULT 100, 
  FOREIGN KEY (`movie_id`) REFERENCES `movies`(`id`) ON DELETE CASCADE
);


CREATE TABLE IF NOT EXISTS `bookings` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `user_id` INT,
  `show_id` INT,
  `booking_time` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  `number_of_seats` INT,
  `status` ENUM('CONFIRMED', 'CANCELLED') DEFAULT 'CONFIRMED',
  FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`show_id`) REFERENCES `shows`(`id`) ON DELETE CASCADE
);


CREATE TABLE IF NOT EXISTS `booked_seats` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `booking_id` INT,
  `show_id` INT,
  `seat_number` VARCHAR(5) NOT NULL, 
  UNIQUE KEY `unique_seat_for_show` (`show_id`, `seat_number`), 
  FOREIGN KEY (`booking_id`) REFERENCES `bookings`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`show_id`) REFERENCES `shows`(`id`) ON DELETE CASCADE
);


INSERT INTO `users` (`username`, `password`) VALUES
('john.doe', 'password'),
('jane.smith', 'password')
ON DUPLICATE KEY UPDATE username=username;


INSERT INTO `movies` (`title`, `genre`, `duration_minutes`, `poster_url`) VALUES
('Inception', 'Sci-Fi', 148, 'https://placehold.co/200x300/000000/FFFFFF?text=Inception'),
('The Dark Knight', 'Action', 152, 'https://placehold.co/200x300/1a1a1a/FFFFFF?text=The+Dark+Knight'),
('Interstellar', 'Sci-Fi', 169, 'https://placehold.co/200x300/000033/FFFFFF?text=Interstellar'),
('Joker', 'Drama', 122, 'https://placehold.co/200x300/4d0000/FFFFFF?text=Joker')
ON DUPLICATE KEY UPDATE title=title;


INSERT INTO `shows` (`movie_id`, `show_time`) VALUES
(1, CONCAT(CURDATE(), ' 14:00:00')),
(1, CONCAT(CURDATE(), ' 17:30:00')),
(1, CONCAT(CURDATE(), ' 21:00:00')),
(2, CONCAT(CURDATE(), ' 15:00:00')),
(2, CONCAT(CURDATE(), ' 18:30:00')),
(3, CONCAT(CURDATE() + INTERVAL 1 DAY, ' 16:00:00')),
(4, CONCAT(CURDATE() + INTERVAL 1 DAY, ' 20:00:00'))
ON DUPLICATE KEY UPDATE movie_id=movie_id;
