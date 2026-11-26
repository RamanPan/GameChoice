--liquibase formatted sql
--changeset gameselector:007-demo-catalog
-- Existing games; educational numerical values, not official ratings or prices.
INSERT INTO genres(id,name) VALUES (900101,'Action');
INSERT INTO genres(id,name) VALUES (900102,'Strategy');
INSERT INTO genres(id,name) VALUES (900103,'RPG');
INSERT INTO genres(id,name) VALUES (900104,'Casual');
INSERT INTO genres(id,name) VALUES (900123,'Indie');
INSERT INTO genres(id,name) VALUES (900125,'Adventure');
INSERT INTO genres(id,name) VALUES (900128,'Simulation');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900001,'Portal 2','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Valve','Valve',2011,1000,98,95,'демонстрационные данные','2026-11-13T00:00:00Z',8,2,8,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/620/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/620/faffc0f560786e2f05104a8d2fac837c6969bf13/header.jpg?t=1790187113','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900001,900101);
INSERT INTO game_genres VALUES (900001,900125);
INSERT INTO game_platforms VALUES (900001,'WINDOWS');
INSERT INTO game_platforms VALUES (900001,'LINUX');
INSERT INTO game_languages VALUES (900001,'en');
INSERT INTO game_languages VALUES (900001,'ru');
INSERT INTO game_modes VALUES (900001,'SINGLE_PLAYER');
INSERT INTO game_modes VALUES (900001,'MULTIPLAYER');
INSERT INTO game_modes VALUES (900001,'COOPERATIVE');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900002,'Stardew Valley','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','ConcernedApe','ConcernedApe',2016,1500,98,89,'демонстрационные данные','2026-11-13T00:00:00Z',50,2,1,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/413150/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/413150/header.jpg?t=1786554168','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900002,900103);
INSERT INTO game_genres VALUES (900002,900123);
INSERT INTO game_genres VALUES (900002,900128);
INSERT INTO game_platforms VALUES (900002,'WINDOWS');
INSERT INTO game_platforms VALUES (900002,'MACOS');
INSERT INTO game_platforms VALUES (900002,'LINUX');
INSERT INTO game_languages VALUES (900002,'en');
INSERT INTO game_languages VALUES (900002,'ru');
INSERT INTO game_modes VALUES (900002,'SINGLE_PLAYER');
INSERT INTO game_modes VALUES (900002,'MULTIPLAYER');
INSERT INTO game_modes VALUES (900002,'COOPERATIVE');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900003,'The Witcher 3: Wild Hunt','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','CD PROJEKT RED','CD PROJEKT RED',2015,2000,96,93,'демонстрационные данные','2026-11-13T00:00:00Z',50,3,50,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/292030/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/292030/4b5b1ba5061b8a992cc69ac58b4245434edb4296/header.jpg?t=1793900434','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900003,900103);
INSERT INTO game_platforms VALUES (900003,'WINDOWS');
INSERT INTO game_languages VALUES (900003,'en');
INSERT INTO game_languages VALUES (900003,'ru');
INSERT INTO game_modes VALUES (900003,'SINGLE_PLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900004,'Terraria','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Re-Logic','Re-Logic',2011,1000,97,83,'демонстрационные данные','2026-11-13T00:00:00Z',50,3,1,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/105600/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/105600/header.jpg?t=1792530636','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900004,900101);
INSERT INTO game_genres VALUES (900004,900103);
INSERT INTO game_genres VALUES (900004,900123);
INSERT INTO game_genres VALUES (900004,900125);
INSERT INTO game_platforms VALUES (900004,'WINDOWS');
INSERT INTO game_platforms VALUES (900004,'MACOS');
INSERT INTO game_platforms VALUES (900004,'LINUX');
INSERT INTO game_languages VALUES (900004,'en');
INSERT INTO game_languages VALUES (900004,'ru');
INSERT INTO game_modes VALUES (900004,'SINGLE_PLAYER');
INSERT INTO game_modes VALUES (900004,'MULTIPLAYER');
INSERT INTO game_modes VALUES (900004,'COOPERATIVE');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900005,'Hollow Knight','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Team Cherry','Team Cherry',2017,1500,97,87,'демонстрационные данные','2026-11-13T00:00:00Z',27,4,9,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/367520/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/367520/3c3489495136b26b34f8a9543c7f5645b99d388c/header.jpg?t=1776125684','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900005,900101);
INSERT INTO game_genres VALUES (900005,900123);
INSERT INTO game_genres VALUES (900005,900125);
INSERT INTO game_platforms VALUES (900005,'WINDOWS');
INSERT INTO game_platforms VALUES (900005,'MACOS');
INSERT INTO game_platforms VALUES (900005,'LINUX');
INSERT INTO game_languages VALUES (900005,'en');
INSERT INTO game_languages VALUES (900005,'ru');
INSERT INTO game_modes VALUES (900005,'SINGLE_PLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900006,'Celeste','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Maddy Makes Games Inc., Extremely OK Games, Ltd.','Maddy Makes Games Inc.',2018,1500,97,92,'демонстрационные данные','2026-11-13T00:00:00Z',8,5,2,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/504230/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/504230/header.jpg?t=1714089525','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900006,900101);
INSERT INTO game_genres VALUES (900006,900123);
INSERT INTO game_genres VALUES (900006,900125);
INSERT INTO game_platforms VALUES (900006,'WINDOWS');
INSERT INTO game_platforms VALUES (900006,'MACOS');
INSERT INTO game_platforms VALUES (900006,'LINUX');
INSERT INTO game_languages VALUES (900006,'en');
INSERT INTO game_languages VALUES (900006,'ru');
INSERT INTO game_modes VALUES (900006,'SINGLE_PLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900007,'Hades','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Supergiant Games','Supergiant Games',2020,2000,98,93,'демонстрационные данные','2026-11-13T00:00:00Z',22,4,15,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/1145360/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1145360/header.jpg?t=1758127023','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900007,900101);
INSERT INTO game_genres VALUES (900007,900103);
INSERT INTO game_genres VALUES (900007,900123);
INSERT INTO game_platforms VALUES (900007,'WINDOWS');
INSERT INTO game_platforms VALUES (900007,'MACOS');
INSERT INTO game_languages VALUES (900007,'en');
INSERT INTO game_languages VALUES (900007,'ru');
INSERT INTO game_modes VALUES (900007,'SINGLE_PLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900008,'Dead Cells','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Motion Twin','Motion Twin',2018,2000,97,89,'демонстрационные данные','2026-11-13T00:00:00Z',15,4,2,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/588650/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/588650/header.jpg?t=1779086887','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900008,900101);
INSERT INTO game_genres VALUES (900008,900123);
INSERT INTO game_genres VALUES (900008,900125);
INSERT INTO game_platforms VALUES (900008,'WINDOWS');
INSERT INTO game_platforms VALUES (900008,'MACOS');
INSERT INTO game_platforms VALUES (900008,'LINUX');
INSERT INTO game_languages VALUES (900008,'en');
INSERT INTO game_languages VALUES (900008,'ru');
INSERT INTO game_modes VALUES (900008,'SINGLE_PLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900009,'Slay the Spire','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Mega Crit','Mega Crit',2019,1800,97,89,'демонстрационные данные','2026-11-13T00:00:00Z',12,4,1,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/646570/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/646570/header.jpg?t=1774015376','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900009,900102);
INSERT INTO game_genres VALUES (900009,900123);
INSERT INTO game_platforms VALUES (900009,'WINDOWS');
INSERT INTO game_platforms VALUES (900009,'MACOS');
INSERT INTO game_platforms VALUES (900009,'LINUX');
INSERT INTO game_languages VALUES (900009,'en');
INSERT INTO game_languages VALUES (900009,'ru');
INSERT INTO game_modes VALUES (900009,'SINGLE_PLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900010,'Into the Breach','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Subset Games','Subset Games',2018,1500,95,90,'демонстрационные данные','2026-11-13T00:00:00Z',6,4,1,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/590380/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/590380/header.jpg?t=1755610784','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900010,900102);
INSERT INTO game_genres VALUES (900010,900103);
INSERT INTO game_genres VALUES (900010,900123);
INSERT INTO game_genres VALUES (900010,900128);
INSERT INTO game_platforms VALUES (900010,'WINDOWS');
INSERT INTO game_platforms VALUES (900010,'MACOS');
INSERT INTO game_platforms VALUES (900010,'LINUX');
INSERT INTO game_languages VALUES (900010,'en');
INSERT INTO game_languages VALUES (900010,'ru');
INSERT INTO game_modes VALUES (900010,'SINGLE_PLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900011,'FTL: Faster Than Light','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Subset Games','Subset Games',2012,1000,95,84,'демонстрационные данные','2026-11-13T00:00:00Z',12,5,1,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/212680/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/212680/f21426ac9ad51338fa33becce88984758e07c38b/header.jpg?t=1748969356','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900011,900102);
INSERT INTO game_genres VALUES (900011,900123);
INSERT INTO game_genres VALUES (900011,900128);
INSERT INTO game_platforms VALUES (900011,'WINDOWS');
INSERT INTO game_platforms VALUES (900011,'MACOS');
INSERT INTO game_platforms VALUES (900011,'LINUX');
INSERT INTO game_languages VALUES (900011,'en');
INSERT INTO game_languages VALUES (900011,'ru');
INSERT INTO game_modes VALUES (900011,'SINGLE_PLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900012,'Factorio','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Wube Software LTD.','Wube Software LTD.',2020,3000,98,90,'демонстрационные данные','2026-11-13T00:00:00Z',50,4,3,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/427520/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/427520/ab9a2df0a77caebde20dc45adc021de8cdcf7cc5/header.jpg?t=1792752343','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900012,900102);
INSERT INTO game_genres VALUES (900012,900104);
INSERT INTO game_genres VALUES (900012,900123);
INSERT INTO game_genres VALUES (900012,900128);
INSERT INTO game_platforms VALUES (900012,'WINDOWS');
INSERT INTO game_platforms VALUES (900012,'MACOS');
INSERT INTO game_platforms VALUES (900012,'LINUX');
INSERT INTO game_languages VALUES (900012,'en');
INSERT INTO game_languages VALUES (900012,'ru');
INSERT INTO game_modes VALUES (900012,'SINGLE_PLAYER');
INSERT INTO game_modes VALUES (900012,'MULTIPLAYER');
INSERT INTO game_modes VALUES (900012,'COOPERATIVE');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900013,'RimWorld','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Ludeon Studios','Ludeon Studios',2018,3000,97,87,'демонстрационные данные','2026-11-13T00:00:00Z',60,4,1,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/294100/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/294100/76e0613b8197327299d5dbabb0a7fd7828a689a2/header.jpg?t=1782756789','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900013,900102);
INSERT INTO game_genres VALUES (900013,900123);
INSERT INTO game_genres VALUES (900013,900128);
INSERT INTO game_platforms VALUES (900013,'WINDOWS');
INSERT INTO game_platforms VALUES (900013,'MACOS');
INSERT INTO game_platforms VALUES (900013,'LINUX');
INSERT INTO game_languages VALUES (900013,'en');
INSERT INTO game_languages VALUES (900013,'ru');
INSERT INTO game_modes VALUES (900013,'SINGLE_PLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900014,'Sid Meier''s Civilization VI','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Firaxis Games, Aspyr (Mac), Aspyr (Linux)','2K, Aspyr (Mac), Aspyr (Linux)',2016,3000,86,88,'демонстрационные данные','2026-11-13T00:00:00Z',25,3,23,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/289070/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/289070/header.jpg?t=1792718069','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900014,900102);
INSERT INTO game_platforms VALUES (900014,'WINDOWS');
INSERT INTO game_platforms VALUES (900014,'MACOS');
INSERT INTO game_platforms VALUES (900014,'LINUX');
INSERT INTO game_languages VALUES (900014,'en');
INSERT INTO game_languages VALUES (900014,'ru');
INSERT INTO game_modes VALUES (900014,'SINGLE_PLAYER');
INSERT INTO game_modes VALUES (900014,'MULTIPLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900015,'Crusader Kings III','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Paradox Development Studio','Paradox Interactive',2020,3500,90,91,'демонстрационные данные','2026-11-13T00:00:00Z',60,4,8,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/1158310/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1158310/8a7e814d13f8e73c0d40471f585ece908f9be282/header.jpg?t=1792414688','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900015,900102);
INSERT INTO game_genres VALUES (900015,900103);
INSERT INTO game_genres VALUES (900015,900128);
INSERT INTO game_platforms VALUES (900015,'WINDOWS');
INSERT INTO game_platforms VALUES (900015,'MACOS');
INSERT INTO game_platforms VALUES (900015,'LINUX');
INSERT INTO game_languages VALUES (900015,'en');
INSERT INTO game_languages VALUES (900015,'ru');
INSERT INTO game_modes VALUES (900015,'SINGLE_PLAYER');
INSERT INTO game_modes VALUES (900015,'MULTIPLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900016,'ELDEN RING','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','FromSoftware, Inc.','FromSoftware, Inc., Bandai Namco Entertainment',2022,4000,93,96,'демонстрационные данные','2026-11-13T00:00:00Z',60,5,60,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/1245620/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1245620/header.jpg?t=1790290043','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900016,900101);
INSERT INTO game_genres VALUES (900016,900103);
INSERT INTO game_platforms VALUES (900016,'WINDOWS');
INSERT INTO game_languages VALUES (900016,'en');
INSERT INTO game_languages VALUES (900016,'ru');
INSERT INTO game_modes VALUES (900016,'SINGLE_PLAYER');
INSERT INTO game_modes VALUES (900016,'MULTIPLAYER');
INSERT INTO game_modes VALUES (900016,'COOPERATIVE');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900017,'Baldur''s Gate 3','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Larian Studios','Larian Studios',2023,4000,96,96,'демонстрационные данные','2026-11-13T00:00:00Z',65,4,150,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/1086940/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1086940/48a2fcbda8565bb45025e98fd8ebde8a7203f6a0/header.jpg?t=1777363040','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900017,900102);
INSERT INTO game_genres VALUES (900017,900103);
INSERT INTO game_genres VALUES (900017,900125);
INSERT INTO game_platforms VALUES (900017,'WINDOWS');
INSERT INTO game_platforms VALUES (900017,'MACOS');
INSERT INTO game_languages VALUES (900017,'en');
INSERT INTO game_languages VALUES (900017,'ru');
INSERT INTO game_modes VALUES (900017,'SINGLE_PLAYER');
INSERT INTO game_modes VALUES (900017,'MULTIPLAYER');
INSERT INTO game_modes VALUES (900017,'COOPERATIVE');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900018,'Cyberpunk 2077','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','CD PROJEKT RED','CD PROJEKT RED',2020,3500,85,86,'демонстрационные данные','2026-11-13T00:00:00Z',25,3,70,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/1091500/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1091500/48a93d6445a67520ea49833c93dae8f2e68fc540/header_alt_assets_9.jpg?t=1794474878','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900018,900103);
INSERT INTO game_platforms VALUES (900018,'WINDOWS');
INSERT INTO game_platforms VALUES (900018,'MACOS');
INSERT INTO game_languages VALUES (900018,'en');
INSERT INTO game_languages VALUES (900018,'ru');
INSERT INTO game_modes VALUES (900018,'SINGLE_PLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900019,'The Elder Scrolls V: Skyrim Special Edition','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Bethesda Game Studios','Bethesda Softworks',2016,2500,94,81,'демонстрационные данные','2026-11-13T00:00:00Z',30,3,12,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/489830/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/489830/header.jpg?t=1786648247','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900019,900103);
INSERT INTO game_platforms VALUES (900019,'WINDOWS');
INSERT INTO game_languages VALUES (900019,'en');
INSERT INTO game_languages VALUES (900019,'ru');
INSERT INTO game_modes VALUES (900019,'SINGLE_PLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900020,'Divinity: Original Sin 2 - Definitive Edition','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Larian Studios','Larian Studios',2017,2500,95,93,'демонстрационные данные','2026-11-13T00:00:00Z',60,4,60,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/435150/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/435150/3f6ee788cb01bd65097c52399d536eb424b4876f/header.jpg?t=1765811123','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900020,900102);
INSERT INTO game_genres VALUES (900020,900103);
INSERT INTO game_genres VALUES (900020,900125);
INSERT INTO game_platforms VALUES (900020,'WINDOWS');
INSERT INTO game_platforms VALUES (900020,'MACOS');
INSERT INTO game_languages VALUES (900020,'en');
INSERT INTO game_languages VALUES (900020,'ru');
INSERT INTO game_modes VALUES (900020,'SINGLE_PLAYER');
INSERT INTO game_modes VALUES (900020,'MULTIPLAYER');
INSERT INTO game_modes VALUES (900020,'COOPERATIVE');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900021,'Disco Elysium - The Final Cut','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','ZA/UM','ZA/UM',2019,2500,94,91,'демонстрационные данные','2026-11-13T00:00:00Z',23,2,20,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/632470/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/632470/816ea59d6d8ac525f79a07c3a7afa94eddb3437c/header.jpg?t=1780913406','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900021,900103);
INSERT INTO game_platforms VALUES (900021,'WINDOWS');
INSERT INTO game_platforms VALUES (900021,'MACOS');
INSERT INTO game_languages VALUES (900021,'en');
INSERT INTO game_languages VALUES (900021,'ru');
INSERT INTO game_modes VALUES (900021,'SINGLE_PLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900022,'Outer Wilds','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Mobius Digital','Annapurna Interactive',2020,2000,95,85,'демонстрационные данные','2026-11-13T00:00:00Z',16,3,8,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/753640/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/753640/079ae4a7ff4b5875adc5c63c4c0b84e5a3e6966b/header.jpg?t=1785424341','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900022,900101);
INSERT INTO game_genres VALUES (900022,900125);
INSERT INTO game_platforms VALUES (900022,'WINDOWS');
INSERT INTO game_languages VALUES (900022,'en');
INSERT INTO game_languages VALUES (900022,'ru');
INSERT INTO game_modes VALUES (900022,'SINGLE_PLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900023,'Subnautica','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Unknown Worlds Entertainment','Unknown Worlds Entertainment',2018,2000,96,87,'демонстрационные данные','2026-11-13T00:00:00Z',30,3,20,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/264710/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/264710/header.jpg?t=1777456112','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900023,900123);
INSERT INTO game_genres VALUES (900023,900125);
INSERT INTO game_platforms VALUES (900023,'WINDOWS');
INSERT INTO game_platforms VALUES (900023,'MACOS');
INSERT INTO game_languages VALUES (900023,'en');
INSERT INTO game_languages VALUES (900023,'ru');
INSERT INTO game_modes VALUES (900023,'SINGLE_PLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900024,'Tomb Raider','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Crystal Dynamics, Eidos-Montréal, Feral Interactive (Mac), Nixxes','Crystal Dynamics, Feral Interactive (Mac)',2013,1500,96,86,'демонстрационные данные','2026-11-13T00:00:00Z',12,3,12,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/203160/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/203160/13a6dfaa4655377988aa627f03b2322f8bf18ec9/header_alt_assets_0.jpg?t=1792674634','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900024,900101);
INSERT INTO game_genres VALUES (900024,900125);
INSERT INTO game_platforms VALUES (900024,'WINDOWS');
INSERT INTO game_platforms VALUES (900024,'MACOS');
INSERT INTO game_languages VALUES (900024,'en');
INSERT INTO game_languages VALUES (900024,'ru');
INSERT INTO game_modes VALUES (900024,'SINGLE_PLAYER');
INSERT INTO game_modes VALUES (900024,'MULTIPLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900025,'Undertale','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','tobyfox','tobyfox',2015,1000,96,92,'демонстрационные данные','2026-11-13T00:00:00Z',7,3,1,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/391540/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/391540/header.jpg?t=1757349115','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900025,900103);
INSERT INTO game_genres VALUES (900025,900123);
INSERT INTO game_platforms VALUES (900025,'WINDOWS');
INSERT INTO game_platforms VALUES (900025,'MACOS');
INSERT INTO game_platforms VALUES (900025,'LINUX');
INSERT INTO game_languages VALUES (900025,'en');
INSERT INTO game_modes VALUES (900025,'SINGLE_PLAYER');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900026,'Cuphead','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.','Studio MDHR Entertainment Inc.','Studio MDHR Entertainment Inc.',2017,1800,96,88,'демонстрационные данные','2026-11-13T00:00:00Z',11,5,4,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/268910/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg?t=1709068852','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900026,900101);
INSERT INTO game_genres VALUES (900026,900123);
INSERT INTO game_platforms VALUES (900026,'WINDOWS');
INSERT INTO game_platforms VALUES (900026,'MACOS');
INSERT INTO game_languages VALUES (900026,'en');
INSERT INTO game_languages VALUES (900026,'ru');
INSERT INTO game_modes VALUES (900026,'SINGLE_PLAYER');
INSERT INTO game_modes VALUES (900026,'MULTIPLAYER');
INSERT INTO game_modes VALUES (900026,'COOPERATIVE');
INSERT INTO games(id,title,description,developer,publisher,release_year,price_rub,player_rating,critic_rating,critic_rating_source,critic_rating_updated_at,main_story_hours,difficulty,disk_gb,min_system_requirements,age_rating,source_url,cover_url,data_source,data_updated_at,is_demo)
VALUES (900027,'Firewatch','Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения. Оценка критиков намеренно отсутствует для проверки исключения.','Campo Santo','Panic, Campo Santo',2016,1500,90,NULL,NULL,NULL,4,1,4,'Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.','12+','https://store.steampowered.com/app/383870/','https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/383870/41a7d0ff4c2dab4ed69c53c9a29c931e6f62948d/header.jpg?t=1755789801','демонстрационные данные','2026-11-13T00:00:00Z',true);
INSERT INTO game_genres VALUES (900027,900123);
INSERT INTO game_genres VALUES (900027,900125);
INSERT INTO game_platforms VALUES (900027,'WINDOWS');
INSERT INTO game_platforms VALUES (900027,'MACOS');
INSERT INTO game_platforms VALUES (900027,'LINUX');
INSERT INTO game_languages VALUES (900027,'en');
INSERT INTO game_languages VALUES (900027,'ru');
INSERT INTO game_modes VALUES (900027,'SINGLE_PLAYER');
SELECT setval(pg_get_serial_sequence('games','id'),(SELECT max(id) FROM games));
SELECT setval(pg_get_serial_sequence('genres','id'),(SELECT max(id) FROM genres));
