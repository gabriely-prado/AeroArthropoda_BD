CREATE TABLE ESPECIE(
	id_especie INT NOT NULL,
	nome VARCHAR(40),
	categoria VARCHAR(40) CHECK (categoria in ('Formiga', 'Gafanhoto', 'Besouro', 'Libélula', 'Joaninha')),
	tem_asa BOOLEAN NOT NULL DEFAULT FALSE,
	PRIMARY KEY (id_especie)
);
SELECT * FROM ESPECIE;
-------------------------------------------------------------------------------------------------
CREATE TABLE FORMIGA(
	id_formiga INT NOT NULL,
	Fnome VARCHAR(40),
	tamanho_mm REAL NOT NULL,
	tipo VARCHAR(40),
	id_especie INT NOT NULL,
	PRIMARY KEY (id_formiga),
	FOREIGN KEY (id_especie) references ESPECIE(id_especie)
);
SELECT * FROM FORMIGA;
--------------------------------------------------------------------------
CREATE TABLE TRIPULANTES(
	id_tripulante INT NOT NULL,
	Tnome VARCHAR(40),
	vali_licenca DATE NOT NULL,
	id_especie INT NOT NULL,
	PRIMARY KEY (id_tripulante),
	FOREIGN KEY (id_especie) references ESPECIE(id_especie)
);
SELECT * FROM TRIPULANTES;
----------------------------------------------------------------------------------------------------------------
CREATE TABLE AVIAO(
	id_aviao INT NOT NULL,
	modelo VARCHAR(20),
	cap_passageiro INT NULL,
	a_status VARCHAR(20) CHECK (a_status in ('Em manutenção', 'Disponível', 'Escalado')) DEFAULT 'Disponível',
	PRIMARY KEY (id_aviao)
);
SELECT * FROM AVIAO;
----------------------------------------------------------------------------------------------------------------
CREATE TABLE VOO(
	id_voo INT NOT NULL,
	dh_partida TIMESTAMP NOT NULL,
	dh_chegada TIMESTAMP,
	v_status VARCHAR(20) CHECK (v_status in ('Em rota', 'Aguardando', 'Cancelado')) DEFAULT 'Aguardando',
	distancia_mm REAL NOT NULL,
	local_origem VARCHAR(40),
	local_destino VARCHAR(40),
	id_aviao INT NOT NULL,
	PRIMARY KEY (id_voo),
	FOREIGN KEY (id_aviao) references AVIAO (id_aviao)
);
SELECT * FROM VOO;
-----------------------------------------------------------------------------------------------------------------
CREATE TABLE BAGAGEM(
	id_bagagem INT NOT NULL,
	descricao VARCHAR(50),
	peso_g REAL,
	id_formiga INT NOT NULL,
	id_voo INT NOT NULL,
	PRIMARY KEY (id_bagagem),
	FOREIGN KEY (id_formiga) references FORMIGA(id_formiga),
	FOREIGN KEY (id_voo) references VOO(id_voo)
);
SELECT * FROM BAGAGEM;
--------------------------------------------------------------------------
CREATE TABLE PARTICIPA(
	id_tripulante INT NOT NULL,
	id_voo INT NOT NULL,
	PRIMARY KEY (id_tripulante, id_voo),
	FOREIGN KEY (id_tripulante) references TRIPULANTES (id_tripulante),
	FOREIGN KEY (id_voo) references VOO (id_voo)
);
SELECT * FROM PARTICIPA;
--------------------------------------------------------------------------
CREATE TABLE EMBARCA(
	id_formiga INT NOT NULL,
	id_voo INT NOT NULL,
	assento INT NOT NULL,
	PRIMARY KEY (id_formiga, id_voo),
	FOREIGN KEY (id_formiga) references FORMIGA (id_formiga),
	FOREIGN KEY (id_voo) references VOO (id_voo)
);
SELECT * FROM EMBARCA;
--------------------------------------------------------------------------
CREATE TABLE RIVALIDADE(
	id_especie1 INT NOT NULL,
	id_especie2 INT NOT NULL,
	motivo VARCHAR(100),
	PRIMARY KEY (id_especie1, id_especie2),
	FOREIGN KEY (id_especie1) references ESPECIE(id_especie),
	FOREIGN KEY (id_especie2) references ESPECIE(id_especie)
);
SELECT * FROM RIVALIDADE;

-- 1. Povoando a tabela ESPECIE (Nomes científicos)
-- Categorias permitidas: 'Formiga', 'Gafanhoto', 'Besouro', 'Libélula'
INSERT INTO ESPECIE (id_especie, nome, categoria, tem_asa) VALUES
(1, 'Atta sexdens', 'Formiga', FALSE),
(2, 'Solenopsis invicta', 'Formiga', FALSE),
(3, 'Linepithema humile', 'Formiga', FALSE),
(4, 'Tropidacris collaris', 'Gafanhoto', TRUE),
(5, 'Schistocerca americana', 'Gafanhoto', TRUE),
(6, 'Dynastes hercules', 'Besouro', TRUE),
(7, 'Coccinella septempunctata', 'Besouro', TRUE),
(8, 'Anax imperator', 'Libélula', TRUE),
(9, 'Erythrodiplax fusca', 'Libélula', TRUE),
(10, 'Camponotus rufipes', 'Formiga', TRUE);

-- 2. Povoando a tabela FORMIGA (Fnome = nomes populares brasileiros, sem formigas aladas)
INSERT INTO FORMIGA (id_formiga, Fnome, tamanho_mm, tipo, id_especie) VALUES
(101, 'Saúva-limão', 5.2, 'Operária', 1),
(102, 'Formiga-argentina', 2.8, 'Operária', 3),
(103, 'Lava-pés', 4.1, 'Operária', 2),
(104, 'Formiga-de-fogo', 5.0, 'Soldado', 2),
(105, 'Formiga-doceira', 2.5, 'Coletora', 3),
(106, 'Formiga-lava-pés', 3.9, 'Exploradora', 2),
(107, 'Saúva-cabeça-de-vidro', 6.4, 'Operária', 1),
(108, 'Saúva-parda', 7.1, 'Soldado', 10);

-- 3. Povoando a tabela TRIPULANTES (Nomes brasileiros e apenas espécies que voam: tem_asa = TRUE)
INSERT INTO TRIPULANTES (id_tripulante, Tnome, vali_licenca, id_especie) VALUES
(201, 'Carlos Eduardo', '2027-08-15', 4),
(202, 'Mariana Silva', '2028-03-20', 6),
(203, 'João Pedro', '2026-12-30', 7),
(204, 'Fernanda Costa', '2027-11-10', 8),
(205, 'Lucas Oliveira', '2027-05-01', 4),
(206, 'Beatriz Santos', '2026-10-12', 5),
(207, 'Rafael Almeida', '2028-01-25', 9);

-- 4. Povoando a tabela AVIAO (Modelos de aviões de papel, max 20 caracteres)
-- Status permitidos: 'Em manutenção', 'Disponível', 'Escalado'
INSERT INTO AVIAO (id_aviao, modelo, cap_passageiro, a_status) VALUES
(301, 'Dardo A4 Clássico', 50, 'Escalado'),
(302, 'Planador Cartolina', 120, 'Escalado'),
(303, 'Caça Post-it Turbo', 30, 'Disponível'),
(304, 'Morcego Sulfite 75g', 45, 'Em manutenção'),
(305, 'Flecha Caderno 90g', 60, 'Disponível');

-- 5. Povoando a tabela VOO (Rotas domésticas curtas entre cômodos e distâncias em mm)
-- Status permitidos: 'Em rota', 'Aguardando', 'Cancelado'
INSERT INTO VOO (id_voo, dh_partida, dh_chegada, v_status, distancia_mm, local_origem, local_destino, id_aviao) VALUES
(401, '2026-12-08 08:00:00', '2026-12-08 08:04:00', 'Em rota', 6500.0, 'Cozinha', 'Quintal', 301),
(402, '2026-12-09 14:00:00', '2026-12-09 14:06:00', 'Aguardando', 9200.5, 'Sala de Estar', 'Varanda', 302),
(403, '2026-12-07 10:00:00', NULL, 'Cancelado', 4800.0, 'Quarto', 'Banheiro', 304),
(404, '2026-12-10 07:30:00', '2026-12-10 07:33:00', 'Aguardando', 5100.0, 'Despensa', 'Cozinha', 303),
(405, '2026-12-08 11:00:00', '2026-12-08 11:08:00', 'Em rota', 11400.0, 'Quintal', 'Área de Serviço', 305);

-- 6. Povoando a tabela RIVALIDADE (Apenas entre espécies de Formigas)
INSERT INTO RIVALIDADE (id_especie1, id_especie2, motivo) VALUES
(1, 2, 'Conflito territorial atrás da geladeira'),
(1, 3, 'Disputa pelos açucareiros da pia da cozinha'),
(2, 3, 'Matou uma formiga da outra espécie'),
(2, 10, 'Assalto de cargas durante o transporte');

-- 7. Povoando a tabela PARTICIPA (Escala de tripulantes nos voos - sem conflito com passageiros)
INSERT INTO PARTICIPA (id_tripulante, id_voo) VALUES
(204, 401), -- Fernanda Costa (Libélula)
(201, 401), -- Carlos Eduardo (Gafanhoto)
(202, 402), -- Mariana Silva (Besouro)
(203, 402), -- João Pedro (Besouro)
(205, 403), -- Lucas Oliveira (Formiga esp. 10 - voo sem passageiros da esp. 2)
(206, 403), -- Beatriz Santos (Gafanhoto)
(207, 404), -- Rafael Almeida (Libélula)
(204, 405); -- Fernanda Costa (Libélula)

-- 8. Povoando a tabela EMBARCA (Passagens e assentos - apenas formigas compatíveis por voo)
INSERT INTO EMBARCA (id_formiga, id_voo, assento) VALUES
-- Voo 401: Apenas espécies 1 (Atta sexdens) - rival de 2 e 3
(101, 401, 12),
(107, 401, 1),
(108, 401, 14),
-- Voo 402: Apenas espécie 2 (Solenopsis invicta) - rival de 1, 3 e 10
(103, 402, 5),
(104, 402, 6),
-- Voo 404: Apenas espécie 3 (Linepithema humile) - rival de 1 e 2
(102, 404, 8),
(105, 404, 9),
-- Voo 405: Apenas espécie 2 (Solenopsis invicta)
(106, 405, 10);

-- 9. Povoando a tabela BAGAGEM (Alinhada aos voos em que cada formiga realmente embarcou)
INSERT INTO BAGAGEM (id_bagagem, descricao, peso_g, id_formiga, id_voo) VALUES
(501, 'Grão de açúcar cristal', 0.15, 101, 401),
(502, 'Farelo de biscoito', 0.35, 107, 401),
(503, 'Pedaço de folha verde', 0.45, 108, 401),
(504, 'Fiapo de tapete', 0.10, 103, 402),
(505, 'Pétala de flor do vaso', 0.30, 104, 402),
(506, 'Migalha de pão francês', 0.40, 102, 404),
(507, 'Gota de suco de laranja', 0.25, 105, 404),
(508, 'Folha seca do jardim', 0.50, 106, 405);

ALTER TABLE EMBARCA
ADD CONSTRAINT uq_voo_assento UNIQUE (id_voo, assento);
ALTER TABLE ESPECIE ADD COLUMN foto_url VARCHAR(100);

UPDATE ESPECIE SET foto_url = 'imagens/' || id_especie || '.png';

ALTER TABLE PARTICIPA
ADD COLUMN funcao VARCHAR(30) DEFAULT 'Piloto';

SELECT * FROM RIVALIDADE
SELECT * FROM PARTICIPA
