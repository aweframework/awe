package com.almis.awe.autoconfigure.constants;

import lombok.Getter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Getter
public class SecurityEndpoints {

  // Authenticated requests
  protected final RequestMatcher[] authenticatedRequestMatchers = {
      PathPatternRequestMatcher.withDefaults().matcher("/action/data*/**"),
      PathPatternRequestMatcher.withDefaults().matcher("/action/update*/**"),
      PathPatternRequestMatcher.withDefaults().matcher("/action/control*/**"),
      PathPatternRequestMatcher.withDefaults().matcher("/action/unique*/**"),
      PathPatternRequestMatcher.withDefaults().matcher("/action/value*/**"),
      PathPatternRequestMatcher.withDefaults().matcher("/action/validate*/**"),
      PathPatternRequestMatcher.withDefaults().matcher("/action/subscribe*/**"),
      PathPatternRequestMatcher.withDefaults().matcher("/action/maintain*/**"),
      PathPatternRequestMatcher.withDefaults().matcher("/action/get-file-maintain/**")
  };

  // Web resources
  protected final RequestMatcher[] webResourcesRequestMatchers = {
      PathPatternRequestMatcher.withDefaults().matcher("/css/**"),
      PathPatternRequestMatcher.withDefaults().matcher("/js/**"),
      PathPatternRequestMatcher.withDefaults().matcher("/fonts/**"),
      PathPatternRequestMatcher.withDefaults().matcher("/images/**"),
      // The sprite of the Lucide icons, drawn on every page (the sign in included)
      PathPatternRequestMatcher.withDefaults().matcher("/icons/**"),
      PathPatternRequestMatcher.withDefaults().matcher("/locales/**"),
      PathPatternRequestMatcher.withDefaults().matcher("/error**"),
      PathPatternRequestMatcher.withDefaults().matcher("/websocket/**"),
      PathPatternRequestMatcher.withDefaults().matcher("/template/**"),
      PathPatternRequestMatcher.withDefaults().matcher("/settings"),
      PathPatternRequestMatcher.withDefaults().matcher("/settings/appearance"),
      PathPatternRequestMatcher.withDefaults().matcher("/locals-*/**")
  };

  // Public actions
  protected final RequestMatcher[] publicActionsRequestMatchers = {
      PathPatternRequestMatcher.withDefaults().matcher("/action/login*"),
      PathPatternRequestMatcher.withDefaults().matcher("/action/logout*"),
      PathPatternRequestMatcher.withDefaults().matcher("/action/get-locals"),
      PathPatternRequestMatcher.withDefaults().matcher("/action/screen-data"),
      PathPatternRequestMatcher.withDefaults().matcher("/action/encrypt"),
      PathPatternRequestMatcher.withDefaults().matcher("/screen/public/**"),
      PathPatternRequestMatcher.withDefaults().matcher("/screen-data/**")
  };
}
