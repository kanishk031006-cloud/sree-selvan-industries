-- ==============================================================================
-- [SAMPLE DEVELOPMENT DATA ONLY - DO NOT RUN AUTOMATICALLY IN PRODUCTION]
-- Sree Selvan Industries - Illustrative Categories & Raw Materials for Dev/QA
-- Replace all sample items and specifications with company-confirmed data.
-- ==============================================================================

INSERT INTO product_categories (name, slug, description, display_order, is_sample_data)
VALUES
    ('Steel Gates', 'steel-gates', '[Sample Data] Custom and standard mild steel and stainless steel entrance gates', 1, TRUE),
    ('Steel Windows', 'steel-windows', '[Sample Data] Residential and commercial fabricated steel window frames', 2, TRUE),
    ('Safety Grills', 'safety-grills', '[Sample Data] Window, balcony, and staircase safety grills', 3, TRUE),
    ('Railings & Balustrades', 'railings', '[Sample Data] Staircase and balcony steel railings', 4, TRUE),
    ('Steel Frames & Trusses', 'steel-frames', '[Sample Data] Structural door frames, roof trusses, and shed frames', 5, TRUE),
    ('Custom Fabrication', 'custom-fabrication', '[Sample Data] Made-to-order architectural and industrial steel works', 6, TRUE)
ON CONFLICT (slug) DO NOTHING;

INSERT INTO material_categories (code, name, description)
VALUES
    ('MS_SQ_PIPE', 'MS Square Pipes', '[Sample Data] Mild steel hollow square structural tubes'),
    ('MS_RECT_PIPE', 'MS Rectangular Pipes', '[Sample Data] Mild steel rectangular hollow sections'),
    ('MS_ROUND_PIPE', 'Round Pipes', '[Sample Data] Mild steel and GI round pipes'),
    ('STEEL_ROD', 'Steel Rods & Bars', '[Sample Data] Solid round/square steel bars'),
    ('FLAT_BAR', 'Flat Bars', '[Sample Data] Mild steel flat bars for frames and brackets'),
    ('STEEL_SHEET', 'Steel Sheets & Plates', '[Sample Data] CR/HR sheets and checkered plates'),
    ('SS_MATERIAL', 'Stainless Steel Materials', '[Sample Data] SS 304/202 pipes, sheets, and fittings'),
    ('WELDING', 'Welding Consumables', '[Sample Data] Welding electrodes, MIG wire, and shielding gas'),
    ('PAINT_FINISH', 'Paint & Finishing Materials', '[Sample Data] Red oxide primer, enamel paints, thinners, and abrasives')
ON CONFLICT (code) DO NOTHING;
