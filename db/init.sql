CREATE DATABASE IF NOT EXISTS banco_sangue CHARACTER SET utf8mb4;
USE banco_sangue;

CREATE TABLE IF NOT EXISTS doador (
  idDoador INT PRIMARY KEY,
  nomeCompleto VARCHAR(150),
  nomePai VARCHAR(150),
  nomeMae VARCHAR(150),
  dataNascimento VARCHAR(20),
  telefone VARCHAR(30),
  genero VARCHAR(20),
  email VARCHAR(150),
  grupoSanguineo VARCHAR(5),
  cidade VARCHAR(100),
  endereco VARCHAR(200)
);

CREATE TABLE IF NOT EXISTS estoque (
  grupoSanguineo VARCHAR(5) PRIMARY KEY,
  unidades INT NOT NULL DEFAULT 0
);

INSERT IGNORE INTO estoque (grupoSanguineo, unidades) VALUES
('A+',10),('A-',5),('B+',8),('B-',3),('AB+',4),('AB-',2),('O+',12),('O-',6);

INSERT IGNORE INTO doador VALUES
(1,'Maria Silva','José Silva','Ana Silva','1990-05-10','18999990001','Feminino','maria@email.com','A+','Araçatuba','Rua das Flores, 100'),
(2,'João Souza','Carlos Souza','Lúcia Souza','1985-08-22','18999990002','Masculino','joao@email.com','O+','Birigui','Av. Brasil, 200');
