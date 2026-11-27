-- Run once on an EXISTING database after a full backup.
ALTER TABLE admin MODIFY password VARCHAR(255) NOT NULL;
ALTER TABLE users MODIFY password VARCHAR(255) NOT NULL;
ALTER TABLE payments ENGINE=InnoDB;
ALTER TABLE payments MODIFY method VARCHAR(200) NOT NULL;
ALTER TABLE frontend ENGINE=InnoDB;
ALTER TABLE deleteduser ENGINE=InnoDB;
ALTER TABLE feedback ENGINE=InnoDB;
ALTER TABLE notification ENGINE=InnoDB;
ALTER TABLE settings ENGINE=InnoDB;
-- Reset only the known sample admin password (MD5 of 123456); first login will set a new 12+ char password.
UPDATE admin SET password='' WHERE username='admin' AND password='e10adc3949ba59abbe56e057f20f883e';
-- Add each index only if it does not already exist in your database.
ALTER TABLE users ADD INDEX idx_users_email (email);
ALTER TABLE payments ADD INDEX idx_payments_sender_confirm (sender, confirm);
ALTER TABLE feedback ADD INDEX idx_feedback_reciver (reciver);
ALTER TABLE notification ADD INDEX idx_notification_receiver_time (notireciver, time);
