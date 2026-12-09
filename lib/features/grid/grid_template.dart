enum GridTemplate { thirds, goldenRatio }

extension GridTemplateLabel on GridTemplate {
  String get label => switch (this) {
        GridTemplate.thirds => 'Rule of Thirds',
        GridTemplate.goldenRatio => 'Golden Ratio',
      };
}
