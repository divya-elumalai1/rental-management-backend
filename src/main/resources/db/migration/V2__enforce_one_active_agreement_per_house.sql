-- A house may have many historical agreements, but only one active
-- agreement at a time.
CREATE UNIQUE INDEX uq_agreement_active_house
    ON agreement (house_uuid)
    WHERE status = 'ACTIVE';
