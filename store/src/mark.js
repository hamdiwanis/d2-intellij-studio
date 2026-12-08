// Marks the shape named by data-mark with the frame the preview draws around the shape at the caret.
document.querySelectorAll('.stage, .stage2').forEach(function (stage) {
  var svg = stage.querySelector('svg');
  if (svg) { svg.removeAttribute('width'); svg.removeAttribute('height'); svg.style.height = '100%'; svg.style.width = '100%'; svg.setAttribute('preserveAspectRatio', 'xMidYMid meet'); }
  var wanted = stage.getAttribute('data-mark');
  if (!wanted) return;
  var groups = stage.querySelectorAll('g[class]');
  for (var i = 0; i < groups.length; i++) {
    if (groups[i].classList[0] !== wanted) continue;
    var shape = groups[i].querySelector('.shape') || groups[i];
    var box = shape.getBBox();
    var mark = document.createElementNS('http://www.w3.org/2000/svg', 'rect');
    mark.setAttribute('class', 'd2-at-caret');
    mark.setAttribute('x', box.x - 6); mark.setAttribute('y', box.y - 6);
    mark.setAttribute('width', box.width + 12); mark.setAttribute('height', box.height + 12); mark.setAttribute('rx', 7);
    groups[i].parentNode.appendChild(mark);
    return;
  }
});
