-- On programme --> Scheduled
INSERT INTO referral_status_transition (id, from_status, to_status, description, created_at, updated_at, deleted_at,
                                        is_continuing, is_visible)
VALUES ('05d1fb1b-5e68-4cc3-959c-7201c107bf4a',
        (SELECT id FROM referral_status_description WHERE description_text = 'On programme'),
        (SELECT id FROM referral_status_description WHERE description_text = 'Scheduled'),
        'The person has been allocated to a scheduled group but has not had their pre-group one-to-one yet.',
        now(),
        null,
        null,
        true,
        false);
