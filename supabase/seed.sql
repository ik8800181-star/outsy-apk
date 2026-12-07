-- Outsy Seed Categories & Interests for Supabase

insert into public.categories (id, display_name, group_name) values
  ('CRICKET', 'Cricket', 'Sports & Fitness'),
  ('FOOTBALL', 'Football', 'Sports & Fitness'),
  ('BASKETBALL', 'Basketball', 'Sports & Fitness'),
  ('BADMINTON', 'Badminton', 'Sports & Fitness'),
  ('TENNIS', 'Tennis', 'Sports & Fitness'),
  ('RUNNING', 'Running', 'Sports & Fitness'),
  ('CYCLING', 'Cycling', 'Sports & Fitness'),
  ('HIKING', 'Hiking', 'Sports & Fitness'),
  ('GYM', 'Gym', 'Sports & Fitness'),
  ('YOGA', 'Yoga', 'Sports & Fitness'),
  ('BOARD_GAMES', 'Board Games', 'Social'),
  ('GROUP_HANGOUTS', 'Group Hangouts', 'Social'),
  ('CAFE_MEETUPS', 'Cafe Meetups', 'Social'),
  ('COMMUNITY_EVENTS', 'Community Events', 'Social'),
  ('FOOD_EXPLORATION', 'Food Exploration', 'Social'),
  ('MOVIE_MEETUPS', 'Movie Meetups', 'Social'),
  ('PHOTOGRAPHY', 'Photography', 'Creative'),
  ('PAINTING', 'Painting', 'Creative'),
  ('SKETCHING', 'Sketching', 'Creative'),
  ('MUSIC', 'Music', 'Creative'),
  ('CONTENT_CREATION', 'Content Creation', 'Creative'),
  ('BOOK_CLUBS', 'Book Clubs', 'Learning & Exploration'),
  ('CODING_MEETUPS', 'Coding Meetups', 'Learning & Exploration'),
  ('WORKSHOPS', 'Workshops', 'Learning & Exploration'),
  ('LANGUAGE_EXCHANGE', 'Language Exchange', 'Learning & Exploration'),
  ('EDUCATIONAL_EVENTS', 'Educational Events', 'Learning & Exploration'),
  ('CITY_EXPLORATION', 'City Exploration', 'Learning & Exploration')
on conflict (id) do nothing;

insert into public.interests (name, category_group) values
  ('Cricket', 'Sports & Fitness'),
  ('Badminton', 'Sports & Fitness'),
  ('Football', 'Sports & Fitness'),
  ('Running', 'Sports & Fitness'),
  ('Hiking', 'Sports & Fitness'),
  ('Yoga', 'Sports & Fitness'),
  ('Board Games', 'Social'),
  ('Cafe Meetups', 'Social'),
  ('Food Exploration', 'Social'),
  ('Photography', 'Creative'),
  ('Sketching', 'Creative'),
  ('Music', 'Creative'),
  ('Book Clubs', 'Learning & Exploration'),
  ('Coding Meetups', 'Learning & Exploration'),
  ('City Exploration', 'Learning & Exploration')
on conflict (name) do nothing;
