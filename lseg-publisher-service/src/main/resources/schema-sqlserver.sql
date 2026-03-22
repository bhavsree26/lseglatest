-- workflow_status: shared workflow read model (SQL Server). Single statement for Spring SQL init (semicolon only at end).
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'workflow_status' AND schema_id = SCHEMA_ID('dbo'))
CREATE TABLE dbo.workflow_status (
    basket_name NVARCHAR(256) NOT NULL PRIMARY KEY,
    phase NVARCHAR(32) NOT NULL,
    detail NVARCHAR(1024) NULL,
    last_success_at DATETIMEOFFSET(7) NULL,
    last_attempt_at DATETIMEOFFSET(7) NULL,
    updated_at DATETIMEOFFSET(7) NOT NULL,
    version BIGINT NOT NULL CONSTRAINT DF_workflow_status_version DEFAULT 0
);
